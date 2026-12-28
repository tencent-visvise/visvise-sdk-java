package com.visvise.sdk;

import com.google.gson.JsonObject;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicSessionCredentials;
import com.qcloud.cos.http.HttpProtocol;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.region.Region;
import com.visvise.sdk.api.VisviseAPI;
import com.visvise.sdk.http.HTTPClient;
import com.visvise.sdk.enums.Environment;
import com.visvise.sdk.enums.ModelStatus;
import com.visvise.sdk.enums.AnimationSubType;
import com.visvise.sdk.enums.ImageCutoutMode;
import com.visvise.sdk.enums.MeshCategory;
import com.visvise.sdk.enums.NodeType;
import com.visvise.sdk.enums.PreprocessType;
import com.visvise.sdk.enums.RiggingAlgoScenario;
import com.visvise.sdk.enums.SegmentViewType;
import com.visvise.sdk.enums.StyleType;
import com.visvise.sdk.exceptions.ErrorFactory;
import com.visvise.sdk.exceptions.WeaverError;
import com.visvise.sdk.http.SSEIterator;
import com.visvise.sdk.models.*;
import com.visvise.sdk.models.ModelInfo;
import com.visvise.sdk.options.*;
import com.visvise.sdk.util.FileTypeUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * VisviseClient is the main entry point for the VISVISE Weaver SDK
 */
public class VisviseClient {
    private static final Logger logger = LoggerFactory.getLogger(VisviseClient.class);

    private final HTTPClient http;
    private final VisviseAPI api;

    /**
     * Create a new VisviseClient with custom options
     */
    public VisviseClient(String appId, String secretKey, ClientOptions opts) {
        if (opts == null) {
            opts = ClientOptions.create();
        }
        String env = opts.getEnv() != null ? opts.getEnv().getValue() : Environment.PROD.getValue();
        int timeout = opts.getTimeout() > 0 ? opts.getTimeout() : 30;
        this.http = new HTTPClient(appId, secretKey, env, timeout);
        this.api = new VisviseAPI(this.http);
    }

    /**
     * Create a new VisviseClient with default options (Env.PROD, Timeout=30)
     */
    public VisviseClient(String appId, String secretKey) {
        this(appId, secretKey, ClientOptions.create());
    }

    /**
     * Returns the underlying API instance
     */
    public VisviseAPI getAPI() {
        return api;
    }


    /**
     * Resolves a file input to a COS URL (without filename parameter)
     */
    private String resolveFile(Object source, boolean isTemp, String rtx) throws WeaverError {
        if (source == null) {
            throw new WeaverError(-1, "File input cannot be null");
        }

        if (source instanceof String) {
            String s = (String) source;
            if (isLocalFile(s)) {
                String filename = Paths.get(s).getFileName().toString();
                return uploadFile(s, filename, false, rtx);
            }
            if (isCosUrl(s)) {
                return s;
            }
            throw new WeaverError(-1, String.format(
                    "Local file not found: %s. If passing a COS URL, it must be a VISVISE platform COS URL (format: https://{bucket}.cos.{region}.myqcloud.com/...)", s));
        }

        if (source instanceof byte[]) {
            byte[] data = (byte[]) source;
            String filename = genRandomFilename(FileTypeUtil.sniffExtension(data, ".bin"));
            return uploadBytes(data, filename, isTemp, rtx);
        }

        if (source instanceof File) {
            File file = (File) source;
            try {
                String filename = file.getName();
                return uploadBytes(Files.readAllBytes(file.toPath()), filename, isTemp, rtx);
            } catch (IOException e) {
                throw new WeaverError(-1, String.format("Failed to read file: %s", e.getMessage()));
            }
        }

        if (source instanceof InputStream) {
            try {
                byte[] data = toByteArray((InputStream) source);
                String filename = genRandomFilename(FileTypeUtil.sniffExtension(data, ".bin"));
                return uploadBytes(data, filename, isTemp, rtx);
            } catch (IOException e) {
                throw new WeaverError(-1, String.format("Failed to read data: %s", e.getMessage()));
            }
        }

        throw new WeaverError(-1, "Unsupported file input type");
    }

    private String resolveModelFile(Object source, boolean isTemp, String rtx) throws WeaverError {
        if (source == null) {
            throw new WeaverError(-1, "Model file input cannot be null");
        }

        if (source instanceof String) {
            String s = (String) source;
            if (isLocalFile(s)) {
                String lower = s.toLowerCase();
                if (lower.endsWith(".fbx") || lower.endsWith(".obj") || lower.endsWith(".glb") || lower.endsWith(".gltf")) {
                    try {
                        byte[] data = Files.readAllBytes(Paths.get(s));
                        String srcFilename = Paths.get(s).getFileName().toString();
                        String stem = srcFilename.substring(0, srcFilename.lastIndexOf('.'));
                        String zipFilename = stem + ".zip";
                        return uploadZip(data, srcFilename, zipFilename, isTemp, rtx);
                    } catch (IOException e) {
                        throw new WeaverError(-1, String.format("Failed to read file: %s", e.getMessage()));
                    }
                }
                String filename = Paths.get(s).getFileName().toString();
                return uploadFile(s, filename, isTemp, rtx);
            }
            if (isCosUrl(s)) {
                return s;
            }
            throw new WeaverError(-1, String.format("Local file not found: %s", s));
        }

        byte[] data;
        if (source instanceof byte[]) {
            data = (byte[]) source;
        } else if (source instanceof File) {
            try {
                data = Files.readAllBytes(((File) source).toPath());
            } catch (IOException e) {
                throw new WeaverError(-1, String.format("Failed to read file: %s", e.getMessage()));
            }
        } else if (source instanceof InputStream) {
            try {
                data = toByteArray((InputStream) source);
            } catch (IOException e) {
                throw new WeaverError(-1, String.format("Failed to read data: %s", e.getMessage()));
            }
        } else {
            throw new WeaverError(-1, "Unsupported model file input type");
        }

        if (isZip(data)) {
            String filename = genRandomFilename(".zip");
            return uploadBytes(data, filename, isTemp, rtx);
        }

        String filename = genRandomFilename(FileTypeUtil.sniffExtension(data, ".fbx"));
        String stem = filename.substring(0, filename.lastIndexOf('.'));
        String zipFilename = stem + ".zip";
        return uploadZip(data, filename, zipFilename, isTemp, rtx);
    }

    private String uploadFile(String path, String filename, boolean isTemp, String rtx) throws WeaverError {
        GetCosCredResult cred = api.getCosCred(isTemp, false, rtx);
        if (cred == null) {
            throw new WeaverError(-1, "Failed to get COS credentials");
        }

        try {
            byte[] data = Files.readAllBytes(Paths.get(path));
            return uploadWithCred(cred, data, filename, isTemp);
        } catch (IOException e) {
            throw new WeaverError(-1, String.format("Failed to read file: %s", e.getMessage()));
        }
    }

    private String uploadBytes(byte[] data, String filename, boolean isTemp, String rtx) throws WeaverError {
        if (filename == null || filename.isEmpty()) {
            filename = genRandomFilename(FileTypeUtil.sniffExtension(data, ".bin"));
        }
        GetCosCredResult cred = api.getCosCred(isTemp, false, rtx);
        if (cred == null) {
            throw new WeaverError(-1, "Failed to get COS credentials");
        }
        return uploadWithCred(cred, data, filename, isTemp);
    }

    private String uploadWithCred(GetCosCredResult cred, byte[] data, String filename, boolean isTemp) throws WeaverError {
        if (filename == null || filename.isEmpty()) {
            filename = String.format("upload_%d.bin", System.currentTimeMillis() % 1000000);
        }

        String cosKey = cred.getPathPrefix().replaceAll("/$", "") + "/" + filename;

        BasicSessionCredentials credentials = new BasicSessionCredentials(
                cred.getCred().getTmpSecretId(),
                cred.getCred().getTmpSecretKey(),
                cred.getCred().getSessionToken()
        );
        Region region = new Region(cred.getRegion());
        ClientConfig clientConfig = new ClientConfig(region);
        clientConfig.setHttpProtocol(HttpProtocol.https);
        COSClient cosClient = new COSClient(credentials, clientConfig);

        try {
            String bucketName = cred.getBucket();
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(data.length);
            ByteArrayInputStream inputStream = new ByteArrayInputStream(data);
            com.qcloud.cos.model.PutObjectRequest putRequest = new com.qcloud.cos.model.PutObjectRequest(bucketName, cosKey, inputStream, metadata);
            cosClient.putObject(putRequest);
        } finally {
            cosClient.shutdown();
        }

        return String.format("https://%s.cos.%s.myqcloud.com/%s", cred.getBucket(), cred.getRegion(), cosKey);
    }

    private String uploadZip(byte[] data, String innerFilename, String zipFilename, boolean isTemp, String rtx) throws WeaverError {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            ZipEntry entry = new ZipEntry(innerFilename);
            zos.putNextEntry(entry);
            zos.write(data);
            zos.closeEntry();
        } catch (IOException e) {
            throw new WeaverError(-1, String.format("Failed to create zip: %s", e.getMessage()));
        }

        return uploadBytes(baos.toByteArray(), zipFilename, isTemp, rtx);
    }

    private String resolveAlgorithmModel(String algorithmModel, NodeType nodeType, AnimationSubType subType, String rtx) throws WeaverError {
        if (algorithmModel != null && !algorithmModel.isEmpty()) {
            return algorithmModel;
        }

        Integer subTypeValue = subType != null ? subType.getValue() : null;
        List<String> models = api.listAlgorithmModel(nodeType.getValue(), subTypeValue, rtx);
        if (models == null || models.isEmpty()) {
            throw new WeaverError(-1, String.format(
                    "No available algorithm model for node_type=%d. Please apply through the platform or specify algorithm_model manually", nodeType.getValue()));
        }

        String selected = models.get(0);
        logger.info("algorithm_model not specified, auto-selecting first available model: {}", selected);
        return selected;
    }

    /**
     * Polls and waits for model generation to complete
     */
    public ModelInfo waitModel(String modelId, WaitOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = WaitOptions.defaults();
        }

        long start = System.currentTimeMillis();
        long interval = opts.getIntervalMillis();
        long timeoutMs = (long) opts.getTimeout() * 1000;

        while (true) {
            long elapsed = System.currentTimeMillis() - start;
            if (elapsed >= timeoutMs) {
                throw ErrorFactory.newPollingTimeoutError(modelId, opts.getTimeout());
            }

            VisviseAPI.ModelListResult result = api.getModelList(
                    Collections.singletonList(modelId), null, null, "", 10, 1, null, null, null, rtx);

            if (result.getModels().isEmpty()) {
                logger.info("Model {} not found, continuing to wait...", modelId);
                sleep(interval);
                continue;
            }

            ModelInfo model = result.getModels().get(0);

            if (model.getStatus() == ModelStatus.SUCCESS.getValue()) {
                logger.info("Model {} generated successfully (time: {}s) output_model={}",
                        modelId, model.getTimeCost(), model.getOutputModel());
                return model;
            }

            if (model.getStatus() == ModelStatus.FAILED.getValue()) {
                String reason = "";
                int code = -1;
                if (model.getFailedReason() != null) {
                    reason = model.getFailedReason().getReason();
                    code = model.getFailedReason().getCode();
                }
                throw ErrorFactory.newModelGenerationError(
                        String.format("Model generation failed: %s", reason),
                        code, modelId, "");
            }

            String statusName = model.getStatus() == ModelStatus.RUNNING.getValue() ? "generating" : "pending";
            logger.info("Model {} {}, remaining time: {}s (waited: {}s)",
                    modelId, statusName, model.getRemainingTime(), elapsed / 1000);
            sleep(interval);
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // High-level methods
    // ════════════════════════════════════════════════════════════════════



    /**
     * Runs a style transfer workflow and synchronously saves its result as an asset.
     */
    public String genStyleTransfer(Object inputView, GenStyleTransferOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenStyleTransferOptions.create();
        }

        String inputUrl = resolveFile(inputView, false, rtx);
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.PREPROCESS_2D, null, rtx);

        String resultImage = api.styleTransfer(inputUrl, opts.getStyleType(), rtx);
        if (resultImage == null || resultImage.isEmpty()) {
            throw new WeaverError(-1, "styleTransfer returned an empty result_image");
        }

        Map<String, Object> params = new HashMap<>();
        params.put("preprocess_type", PreprocessType.STYLIZED.getValue());
        if (resolvedModel != null && !resolvedModel.isEmpty()) {
            params.put("algorithm_model", resolvedModel);
        }
        params.put("style_param", new StyleParam(opts.getStyleType(), resultImage).toMap());

        return api.genPreprocess(opts.getName(), inputUrl, params, rtx);
    }

    /**
     * Runs a pattern auto-removal workflow and synchronously saves its result as an asset.
     */
    public String genPatterAutoRemove(Object inputView, GenPatterAutoRemoveOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenPatterAutoRemoveOptions.create();
        }

        String inputUrl = resolveFile(inputView, false, rtx);
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.PREPROCESS_2D, null, rtx);

        String resultImage = api.patterAutoRemove(inputUrl, rtx);
        if (resultImage == null || resultImage.isEmpty()) {
            throw new WeaverError(-1, "patterAutoRemove returned an empty result_image");
        }

        Map<String, Object> params = new HashMap<>();
        params.put("preprocess_type", PreprocessType.PATTERNED.getValue());
        if (resolvedModel != null && !resolvedModel.isEmpty()) {
            params.put("algorithm_model", resolvedModel);
        }
        params.put("remove_pattern_param", new RemovePatternParam(resultImage).toMap());

        return api.genPreprocess(opts.getName(), inputUrl, params, rtx);
    }

    /**
     * Generates multi-view images from an image
     */
    public String gen360(Object mainView, Gen360Options opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = Gen360Options.create();
        }

        String mainUrl = resolveFile(mainView, false, rtx);
        View view = new View(mainUrl);

        if (opts.getBackView() != null) {
            String backUrl = resolveFile(opts.getBackView(), false, rtx);
            view.setBackView(backUrl);
        }
        if (opts.getLeftView() != null) {
            String leftUrl = resolveFile(opts.getLeftView(), false, rtx);
            view.setLeftView(leftUrl);
        }
        if (opts.getRightView() != null) {
            String rightUrl = resolveFile(opts.getRightView(), false, rtx);
            view.setRightView(rightUrl);
        }

        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.IMG_TO_360, null, rtx);

        Map<String, Object> img360 = new HashMap<>();
        img360.put("algorithm_model", resolvedModel);
        img360.put("output_model_format", opts.getOutputModelFormat().getValue());
        img360.put("face_type", opts.getFaceType().getValue());
        if (opts.getEnableAPose() != null) {
            img360.put("enable_a_pose", opts.getEnableAPose());
        }
        if (opts.getPrompt() != null && !opts.getPrompt().isEmpty()) {
            img360.put("prompt", opts.getPrompt());
        }
        if (opts.getStyle() != null && !opts.getStyle().isEmpty()) {
            img360.put("style", opts.getStyle());
        }
        if (opts.getEnableHeadRefinement() != null) {
            img360.put("enable_head_refinement", opts.getEnableHeadRefinement());
        }
        if (opts.getAspectRatio() != null && !opts.getAspectRatio().isEmpty()) {
            img360.put("aspect_ratio", opts.getAspectRatio());
        }
        if (opts.getEnableBackgroundRemoval() != null) {
            img360.put("enable_background_removal", opts.getEnableBackgroundRemoval());
        }
        if (opts.getSeed() != null) {
            img360.put("seed", opts.getSeed());
        }
        if (opts.getEnable15Deg() != null) {
            img360.put("enable_15deg", opts.getEnable15Deg());
        }
        if (opts.getEnableBoxGuidedMatte() != null) {
            img360.put("enable_box_guided_matte", opts.getEnableBoxGuidedMatte());
        }

        if (opts.getExtraReferences() != null && !opts.getExtraReferences().isEmpty()) {
            img360.put("extra_references", resolveExtraReferences(opts.getExtraReferences(), rtx));
        }
        if (opts.getRevision() != null) {
            img360.put("revision", resolveRevision(opts.getRevision(), rtx));
        }

        Map<String, Object> params = new HashMap<>();
        params.put("image_gen_360_params", img360);
        return api.genMultiViews(opts.getName(), view, params, rtx);
    }

    /**
     * Uploads the image-to-360 reference images and returns the parameter list ready to be sent.
     */
    private List<Map<String, Object>> resolveExtraReferences(List<ImageGen360ExtraReference> refs, String rtx)
            throws WeaverError {
        List<Map<String, Object>> result = new ArrayList<>();
        for (ImageGen360ExtraReference ref : refs) {
            String path = resolveFile(ref.getPath(), false, rtx);
            Map<String, Object> item = new HashMap<>();
            item.put("path", path);
            if (ref.getPrompt() != null && !ref.getPrompt().isEmpty()) {
                item.put("prompt", ref.getPrompt());
            }
            result.add(item);
        }
        return result;
    }

    /**
     * Uploads the views of the image-to-360 revision parameters and returns the parameter object.
     */
    private Map<String, Object> resolveRevision(ImageGen360Revision revision, String rtx) throws WeaverError {
        Map<String, Object> result = new HashMap<>();
        if (revision.getCaption() != null && !revision.getCaption().isEmpty()) {
            result.put("caption", revision.getCaption());
        }
        if (revision.getPrompt() != null && !revision.getPrompt().isEmpty()) {
            result.put("prompt", revision.getPrompt());
        }
        ImageGen360RevisionViews views = revision.getViews();
        if (views == null) {
            return result;
        }

        Map<String, Object> viewMap = new HashMap<>();
        putResolvedView(viewMap, "main_view", views.getMainView(), rtx);
        putResolvedView(viewMap, "back_view", views.getBackView(), rtx);
        putResolvedView(viewMap, "left_view", views.getLeftView(), rtx);
        putResolvedView(viewMap, "right_view", views.getRightView(), rtx);
        putResolvedView(viewMap, "top_view", views.getTopView(), rtx);
        putResolvedView(viewMap, "bottom_view", views.getBottomView(), rtx);
        putResolvedView(viewMap, "front_view", views.getFrontView(), rtx);
        putResolvedView(viewMap, "front_left_view", views.getFrontLeftView(), rtx);
        putResolvedView(viewMap, "front_right_view", views.getFrontRightView(), rtx);
        if (!viewMap.isEmpty()) {
            result.put("views", viewMap);
        }
        return result;
    }

    /**
     * Resolves a single revision view file and puts it into the target map when present.
     */
    private void putResolvedView(Map<String, Object> target, String key, Object source, String rtx) throws WeaverError {
        if (source == null) {
            return;
        }
        if (source instanceof String && ((String) source).isEmpty()) {
            return;
        }
        target.put(key, resolveFile(source, false, rtx));
    }

    /**
     * Generates a high-detail 3D model from images
     */
    public String genHighModel(Object mainView, GenHighModelOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenHighModelOptions.create();
        }

        View view = new View();
        String mainUrl = resolveFile(mainView, false, rtx);
        view.setMainView(mainUrl);

        if (opts.getBackView() != null) {
            view.setBackView(resolveFile(opts.getBackView(), false, rtx));
        }
        if (opts.getLeftView() != null) {
            view.setLeftView(resolveFile(opts.getLeftView(), false, rtx));
        }
        if (opts.getRightView() != null) {
            view.setRightView(resolveFile(opts.getRightView(), false, rtx));
        }

        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.IMG_TO_3D_HIGH, null, rtx);

        Map<String, Object> imgParams = new HashMap<>();
        imgParams.put("algorithm_model", resolvedModel);
        imgParams.put("output_model_format", opts.getOutputModelFormat().getValue());
        imgParams.put("face_type", opts.getFaceType().getValue());
        if (opts.getFaceNum() != null) {
            imgParams.put("face_num", opts.getFaceNum());
        }
        if (opts.getEnablePbr() != null) {
            imgParams.put("enable_pbr", opts.getEnablePbr());
        }
        if (opts.getStrictMode() != null) {
            imgParams.put("strict_mode", opts.getStrictMode());
        }
        if (opts.getSegmentModelId() != null && !opts.getSegmentModelId().isEmpty()) {
            imgParams.put("segment_model_id", opts.getSegmentModelId());
        }
        if (opts.getComponentLabel() != null) {
            imgParams.put("component_label", opts.getComponentLabel());
        }
        if (opts.getInputPkg() != null) {
            imgParams.put("input_pkg", opts.getInputPkg());
        }
        if (opts.getSeed() != null) {
            imgParams.put("seed", opts.getSeed());
        }
        if (opts.getVerbose() != null) {
            imgParams.put("verbose", opts.getVerbose());
        }
        if (opts.getInputModel() != null) {
            imgParams.put("input_model", opts.getInputModel());
        }
        if (opts.getResolution() != null) {
            imgParams.put("resolution", opts.getResolution());
        }
        if (opts.getPreparation() != null) {
            imgParams.put("preparation", opts.getPreparation());
        }
        if (opts.getPostprocessMode() != null) {
            imgParams.put("postprocess_mode", opts.getPostprocessMode());
        }
        if (opts.getSculptMethod() != null) {
            imgParams.put("sculpt_method", opts.getSculptMethod());
        }


        Map<String, Object> genParams = new HashMap<>();
        genParams.put("image_gen_model_params", imgParams);
        List<String> modelIds = api.gen3DModel(opts.getName(), NodeType.IMG_TO_3D_HIGH.getValue(),
                genParams, view, "", "", "", rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Generates a mid-detail 3D model from images.
     * If either model_id_360 or segment_model_id is provided in opts, the view parameters (mainView/backView/leftView/rightView)
     * will NOT be resolved and can be null.
     */
    public String genMidModel(Object mainView, Object backView, Object leftView, Object rightView, GenMidModelOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenMidModelOptions.create();
        }

        View view = new View();
        // Only resolve views when neither model_id_360 nor segment_model_id is provided
        if ((opts.getModelId360() == null || opts.getModelId360().isEmpty())
                && (opts.getSegmentModelId() == null || opts.getSegmentModelId().isEmpty())) {
            view.setMainView(resolveFile(mainView, false, rtx));
            if (backView != null) {
                view.setBackView(resolveFile(backView, false, rtx));
            }
            if (leftView != null) {
                view.setLeftView(resolveFile(leftView, false, rtx));
            }
            if (rightView != null) {
                view.setRightView(resolveFile(rightView, false, rtx));
            }
        }

        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.IMG_TO_3D_MID, null, rtx);

        Map<String, Object> imgParams = new HashMap<>();
        imgParams.put("algorithm_model", resolvedModel);
        imgParams.put("output_model_format", opts.getOutputModelFormat().getValue());
        imgParams.put("face_type", opts.getFaceType().getValue());
        if (opts.getSegmentModelId() != null && !opts.getSegmentModelId().isEmpty()) {
            imgParams.put("segment_model_id", opts.getSegmentModelId());
        }
        if (opts.getModelId360() != null && !opts.getModelId360().isEmpty()) {
            imgParams.put("model_id_360", opts.getModelId360());
        }
        if (opts.getComponentLabel() != null) {
            imgParams.put("component_label", opts.getComponentLabel());
        }
        if (opts.getFaceNum() != null) {
            imgParams.put("face_num", opts.getFaceNum());
        }
        if (opts.getModelSize() != null) {
            imgParams.put("model_size", opts.getModelSize());
        }
        if (opts.getSkip360Preprocess() != null) {
            imgParams.put("skip_360_preprocess", opts.getSkip360Preprocess());
        }
        if (opts.getSkipRemoveBackground() != null) {
            imgParams.put("skip_remove_background", opts.getSkipRemoveBackground());
        }
        if (opts.getGroupIds() != null) {
            imgParams.put("group_ids", resolveFile(opts.getGroupIds(), false, rtx));
        }
        if (opts.getPartMeshPath() != null) {
            imgParams.put("part_mesh_path", resolveFile(opts.getPartMeshPath(), false, rtx));
        }
        if (opts.getLabelToId() != null) {
            imgParams.put("label_to_id", resolveFile(opts.getLabelToId(), false, rtx));
        }
        if (opts.getServerType() != null) {
            imgParams.put("server_type", opts.getServerType());
        }

        Map<String, Object> genParams = new HashMap<>();
        genParams.put("image_gen_model_params", imgParams);
        List<String> modelIds = api.gen3DModel(opts.getName(), NodeType.IMG_TO_3D_MID.getValue(),
                genParams, view, "", "", "", rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Generates a low-detail 3D model from images
     */
    public String genLowModel(Object mainView, GenLowModelOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenLowModelOptions.create();
        }

        View view = new View();
        view.setMainView(resolveFile(mainView, false, rtx));
        if (opts.getBackView() != null) {
            view.setBackView(resolveFile(opts.getBackView(), false, rtx));
        }
        if (opts.getLeftView() != null) {
            view.setLeftView(resolveFile(opts.getLeftView(), false, rtx));
        }
        if (opts.getRightView() != null) {
            view.setRightView(resolveFile(opts.getRightView(), false, rtx));
        }

        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.IMG_TO_3D_LOW, null, rtx);

        Map<String, Object> imgParams = new HashMap<>();
        imgParams.put("algorithm_model", resolvedModel);
        imgParams.put("output_model_format", opts.getOutputModelFormat().getValue());
        imgParams.put("face_type", opts.getFaceType().getValue());

        Map<String, Object> genParams = new HashMap<>();
        genParams.put("image_gen_model_params", imgParams);
        List<String> modelIds = api.gen3DModel(opts.getName(), NodeType.IMG_TO_3D_LOW.getValue(),
                genParams, view, "", "", "", rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Performs mesh refinement/optimization
     */
    public String genMeshRefine(Object modelPath, GenMeshRefineOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenMeshRefineOptions.create();
        }

        String cosUrl = resolveModelFile(modelPath, false, rtx);
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.MESH_REFINE, null, rtx);

        Map<String, Object> params = new HashMap<>();
        params.put("algorithm_model", resolvedModel);
        params.put("input_model_format", opts.getInputModelFormat().getValue());
        if (opts.getMode() != null) {
            params.put("mode", opts.getMode().getValue());
        }
        if (opts.getFaceNum() != null) {
            params.put("face_num", opts.getFaceNum());
        }
        if (opts.getColorModel() != null) {
            String colorUrl = resolveModelFile(opts.getColorModel(), false, rtx);
            params.put("color_model", colorUrl);
        }
        if (opts.getBaseColorImage() != null) {
            String imageUrl = resolveFile(opts.getBaseColorImage(), false, rtx);
            params.put("basecolor_image", imageUrl);
        }

        Map<String, Object> genParams = new HashMap<>();
        genParams.put("mesh_refine_params", params);
        List<String> modelIds = api.gen3DModel(opts.getName(), NodeType.MESH_REFINE.getValue(),
                genParams, null, cosUrl, "", "", rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Performs re-topology on a model.
     * parentModelId 用于两段式自研（VV）重拓扑：指向第一段「重拓扑-连通体」资产（node_type=19）。
     */
    public String genRetopology(Object modelPath, GenRetopologyOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenRetopologyOptions.create();
        }

        String cosUrl = resolveModelFile(modelPath, false, rtx);
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.RE_TOPOLOGY, null, rtx);

        Map<String, Object> params = new HashMap<>();
        params.put("algorithm_model", resolvedModel);
        params.put("output_model_format", opts.getOutputModelFormat().getValue());
        params.put("face_type", opts.getFaceType().getValue());
        if (opts.getDetailLevel() != null) {
            params.put("detail_level", opts.getDetailLevel().getValue());
        }
        if (opts.getFaceNum() != null) {
            params.put("face_num", opts.getFaceNum());
        }
        if (opts.getSmoothStrength() != null) {
            params.put("smooth_strength", opts.getSmoothStrength());
        }
        if (opts.getDisableNormalization() != null) {
            params.put("disable_normalization", opts.getDisableNormalization());
        }


        Map<String, Object> genParams = new HashMap<>();
        genParams.put("re_topology_params", params);

        Gen3DModelRequest req = new Gen3DModelRequest();
        req.setName(opts.getName());
        req.setNodeType(NodeType.RE_TOPOLOGY.getValue());
        req.setParams(genParams);
        req.setParentModelId(opts.getParentModelId());
        req.setInputModel(cosUrl);

        List<String> modelIds = api.gen3DModel(req, rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Creates a re-topology connected-component task (node_type=19).
     * It is the first stage of the two-stage VISVISE (VV) re-topology flow: the task produces the
     * connected-component meshes and the grouping data files (the artifact is returned in the asset's
     * output_model zip).
     *
     * After the artifact is edited on the frontend, call saveRTPConnected to save it and use the
     * returned model_id as the parent_model_id of genRetopology (second stage).
     */
    public String genRTPConnected(Object modelPath, GenRTPConnectedOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenRTPConnectedOptions.create();
        }

        String cosUrl = resolveModelFile(modelPath, false, rtx);
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.RE_TOPOLOGY_CONNECTED, null, rtx);

        Map<String, Object> lodParams = new HashMap<>();
        lodParams.put("algorithm_model", resolvedModel);

        Map<String, Object> genParams = new HashMap<>();
        genParams.put("lod_params", lodParams);

        Gen3DModelRequest req = new Gen3DModelRequest();
        req.setName(opts.getName());
        req.setNodeType(NodeType.RE_TOPOLOGY_CONNECTED.getValue());
        req.setParams(genParams);
        req.setInputModel(cosUrl);

        List<String> modelIds = api.gen3DModel(req, rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Saves the edited connected-component artifact as a new re-topology connected-component asset
     * (node_type=19). It is a synchronous interface: on success a new model_id is returned and the asset
     * is created in the generated state (status=3), no polling needed.
     *
     * modelId: the first-stage (connected-component grouping) asset ID.
     * outputModel: the connected-component artifact zip; a local path is uploaded to the current
     * account's COS directory automatically, a COS URL is used as is.
     * name: the name of the new asset.
     */
    public String saveRTPConnected(String modelId, Object outputModel, String name, String rtx) throws WeaverError {
        String outputUrl = resolveFile(outputModel, false, rtx);
        SaveRTPConnectedResult result = api.saveRTPConnected(modelId, outputUrl, name, rtx);
        return result == null ? null : result.getModelId();
    }

    /**
     * Generates LOD (Level of Detail) models
     */
    public List<String> genLOD(Object modelPath, List<ReduceFace> reduceFaces, GenLODOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenLODOptions.create();
        }

        String cosUrl = resolveModelFile(modelPath, false, rtx);
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.LOD, null, rtx);

        List<Map<String, Object>> reduceFacesData = new ArrayList<>();
        for (ReduceFace rf : reduceFaces) {
            reduceFacesData.add(rf.toMap());
        }

        Map<String, Object> lodParams = new HashMap<>();
        lodParams.put("algorithm_model", resolvedModel);
        lodParams.put("output_model_format", opts.getOutputModelFormat().getValue());
        lodParams.put("reduce_faces", reduceFacesData);
        lodParams.put("gen_times", opts.getGenTimes());
        lodParams.put("enable_qc", opts.isEnableQC());

        Map<String, Object> genParams = new HashMap<>();
        genParams.put("lod_params", lodParams);
        return api.gen3DModel(opts.getName(), NodeType.LOD.getValue(),
                genParams, null, cosUrl, "", "", rtx);
    }

    /**
     * Performs UV unwrapping on a model
     */
    public String genUV(Object modelPath, GenUVOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenUVOptions.create();
        }

        String cosUrl = resolveModelFile(modelPath, false, rtx);
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.UV, null, rtx);

        Map<String, Object> uvParams = new HashMap<>();
        uvParams.put("algorithm_model", resolvedModel);
        if (opts.getEnableAutoSmoothing() != null) {
            uvParams.put("enable_auto_smoothing", opts.getEnableAutoSmoothing());
        }
        if (opts.getOutputModelFormat() != null) {
            uvParams.put("output_model_format", opts.getOutputModelFormat().getValue());
        }
        if (opts.getLightmapResolution() != null) {
            uvParams.put("lightmap_resolution", opts.getLightmapResolution());
        }
        if (opts.getUvIslandPadding() != null) {
            uvParams.put("uv_island_padding", opts.getUvIslandPadding());
        }
        if (opts.getPackIntoSameUvSpace() != null) {
            uvParams.put("pack_into_same_uv_space", opts.getPackIntoSameUvSpace());
        }
        if (opts.getUvOverlap() != null) {
            uvParams.put("uv_overlap", opts.getUvOverlap());
        }

        Map<String, Object> genParams = new HashMap<>();
        genParams.put("uv_params", uvParams);
        List<String> modelIds = api.gen3DModel(opts.getName(), NodeType.UV.getValue(),
                genParams, null, cosUrl, "", "", rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Generates textures for a model
     */
    public String genTexture(Object modelPath, GenTextureOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenTextureOptions.create();
        }

        View inputView = opts.getInputView();
        if ((inputView == null || inputView.getMainView() == null || inputView.getMainView().isEmpty())
                && (opts.getPrompt() == null || opts.getPrompt().isEmpty())) {
            throw new WeaverError(-1, "gen_texture requires either input_view.main_view or prompt");
        }

        String cosUrl = resolveModelFile(modelPath, false, rtx);
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.TEXTURE, null, rtx);

        Map<String, Object> texParams = new HashMap<>();
        texParams.put("algorithm_model", resolvedModel);
        if (opts.getResolution() != null) {
            texParams.put("resolution", opts.getResolution());
        }
        if (opts.getUnwarpUV() != null) {
            texParams.put("unwarp_uv", opts.getUnwarpUV());
        }
        if (opts.getPrompt() != null && !opts.getPrompt().isEmpty()) {
            texParams.put("prompt", opts.getPrompt());
        }

        View resolvedView = null;
        if (inputView != null) {
            resolvedView = new View();
            if (inputView.getMainView() != null && !inputView.getMainView().isEmpty()) {
                resolvedView.setMainView(resolveFile(inputView.getMainView(), false, rtx));
            }
            if (inputView.getBackView() != null && !inputView.getBackView().isEmpty()) {
                resolvedView.setBackView(resolveFile(inputView.getBackView(), false, rtx));
            }
            if (inputView.getLeftView() != null && !inputView.getLeftView().isEmpty()) {
                resolvedView.setLeftView(resolveFile(inputView.getLeftView(), false, rtx));
            }
            if (inputView.getRightView() != null && !inputView.getRightView().isEmpty()) {
                resolvedView.setRightView(resolveFile(inputView.getRightView(), false, rtx));
            }
        }

        Map<String, Object> genParams = new HashMap<>();
        genParams.put("tex_params", texParams);
        List<String> modelIds = api.gen3DModel(opts.getName(), NodeType.TEXTURE.getValue(),
                genParams, resolvedView, cosUrl, "", "", rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Performs skeleton rigging on a model
     */
    public String genRigging(Object modelPath, GenRiggingOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenRiggingOptions.create();
        }

        // Auto-set algo_scenario for humanoid if not specified
        if (opts.getMeshCategory() == MeshCategory.HUMANOID && opts.getAlgoScenario() == null) {
            opts.setAlgoScenario(RiggingAlgoScenario.AUTO_GEN);
        }

        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.RIGGING, null, rtx);

        Map<String, Object> jsonData = new HashMap<>();
        Map<String, Object> config = new HashMap<>();
        config.put("mesh_category", opts.getMeshCategory().getValue());
        config.put("algo_name", resolvedModel);
        config.put("generate_root", opts.getGenerateRoot());
        config.put("temperature", opts.getTemperature());
        config.put("num_beams", opts.getNumBeams());
        if (opts.getAlgoScenario() != null) {
            config.put("algo_scenario", opts.getAlgoScenario().getValue());
        }
        jsonData.put("config", config);

        Map<String, Object> selection = new HashMap<>();
        if (opts.getMeshNames() != null && !opts.getMeshNames().isEmpty()) {
            selection.put("mesh_names", opts.getMeshNames());
        }
        jsonData.put("selection", selection);

        byte[] zipBytes = buildModelZip(modelPath, jsonData);
        String cosUrl = uploadBytes(zipBytes, "", false, rtx);

        Map<String, Object> riggingParams = new HashMap<>();
        riggingParams.put("algorithm_model", resolvedModel);
        if (opts.getTemplateSkeleton() != null) {
            String skeletonUrl = resolveModelFile(opts.getTemplateSkeleton(), false, rtx);
            riggingParams.put("template_skeleton", skeletonUrl);
        }
        if (opts.getEnableAutoSkinning() != null) {
            riggingParams.put("enable_auto_skinning", opts.getEnableAutoSkinning());
        }

        Map<String, Object> genParams = new HashMap<>();
        genParams.put("go_rigging_params", riggingParams);
        List<String> modelIds = api.gen3DModel(opts.getName(), NodeType.RIGGING.getValue(),
                genParams, null, cosUrl, "", "", rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Performs skinning on a rigged model
     */
    public String genSkinning(Object modelPath, GenSkinningOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            throw new WeaverError(-1, "gen_skinning requires opts with mesh_names and joint_names");
        }
        if (opts.getMeshNames() == null || opts.getMeshNames().isEmpty()
                || opts.getJointNames() == null || opts.getJointNames().isEmpty()) {
            throw new WeaverError(-1, "gen_skinning requires mesh_names and joint_names");
        }

        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.SKINNING, null, rtx);

        Map<String, Object> jsonData = new HashMap<>();
        Map<String, Object> config = new HashMap<>();
        config.put("algo_name", resolvedModel);
        jsonData.put("config", config);
        Map<String, Object> selection = new HashMap<>();
        selection.put("mesh_names", opts.getMeshNames());
        selection.put("joint_names", opts.getJointNames());
        jsonData.put("selection", selection);

        byte[] zipBytes = buildModelZip(modelPath, jsonData);
        String cosUrl = uploadBytes(zipBytes, "", false, rtx);

        List<String> modelIds = api.gen3DModel(opts.getName(), NodeType.SKINNING.getValue(),
                new HashMap<>(), null, cosUrl, "", "", rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Generates animation from video
     */
    public String genVideoMotion(Object modelPath, Object videoPath, GenVideoMotionOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenVideoMotionOptions.create();
        }

        String modelUrl = resolveModelFile(modelPath, false, rtx);
        String videoUrl = resolveFile(videoPath, false, rtx);

        AnimationSubType subType = AnimationSubType.VIDEO;
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.ANIMATION, subType, rtx);

        Map<String, Object> framing = new HashMap<>();
        framing.put("algorithm_model", resolvedModel);
        framing.put("output_model_format", opts.getOutputModelFormat().getValue());
        if (opts.getWithHand() != null) {
            framing.put("with_hand", opts.getWithHand());
        }
        if (opts.getMultipleTrack() != null) {
            framing.put("multiple_track", opts.getMultipleTrack());
        }
        if (opts.getRotateAxisAngle() != null && opts.getRotateAxisAngle().length == 3) {
            framing.put("rotate_axis_angle", Arrays.stream(opts.getRotateAxisAngle()).boxed().collect(Collectors.toList()));
        }

        Map<String, Object> genParams = new HashMap<>();
        genParams.put("framing_ai_params", framing);
        List<String> modelIds = api.gen3DModel(opts.getName(), NodeType.ANIMATION.getValue(),
                genParams, null, modelUrl, "", videoUrl, rtx);
        return modelIds != null && !modelIds.isEmpty() ? modelIds.get(0) : null;
    }

    /**
     * Generates animation from text prompts.
     * Supports single-segment (prompt) and multi-segment (segments) modes;
     * non-empty segments take priority over prompt.
     */
    public List<String> genTextMotion(Object modelPath, GenTextMotionOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenTextMotionOptions.create();
        }

        String modelUrl = resolveModelFile(modelPath, false, rtx);

        AnimationSubType subType = AnimationSubType.TEXT;
        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.ANIMATION, subType, rtx);

        Map<String, Object> framingParams = new HashMap<>();
        framingParams.put("algorithm_model", resolvedModel);
        framingParams.put("output_model_format", opts.getOutputModelFormat().getValue());

        List<MotionSegment> segments = opts.getSegments();
        if (segments != null && !segments.isEmpty()) {
            // segments 优先：以多段为准，忽略 prompt
            List<Map<String, Object>> segmentMaps = new ArrayList<>();
            for (MotionSegment seg : segments) {
                segmentMaps.add(seg.toMap());
            }
            framingParams.put("segments", segmentMaps);
        } else {
            if (opts.getPrompt() == null || opts.getPrompt().isEmpty()) {
                throw new WeaverError(-1, "gen_text_motion requires either prompt (single-segment) or segments (multi-segment)");
            }
            framingParams.put("prompt", opts.getPrompt());
            // duration 仅在单段 prompt 模式下生效
            if (opts.getDuration() != null) {
                framingParams.put("duration", opts.getDuration());
            }
        }
        if (opts.getEnableRewrite() != null) {
            framingParams.put("enable_rewrite", opts.getEnableRewrite());
        }
        if (opts.getEnableLoop() != null) {
            framingParams.put("enable_loop", opts.getEnableLoop());
        }
        if (opts.getLoopFrames() != null) {
            framingParams.put("loop_frames", opts.getLoopFrames());
        }
        if (opts.getRootPositionHardConstraint() != null) {
            framingParams.put("root_position_hard_constraint", opts.getRootPositionHardConstraint());
        }
        if (opts.getRootHeadingHardConstraint() != null) {
            framingParams.put("root_heading_hard_constraint", opts.getRootHeadingHardConstraint());
        }
        if (opts.getKeyframeHardConstraint() != null) {
            framingParams.put("keyframe_hard_constraint", opts.getKeyframeHardConstraint());
        }
        if (opts.getPoseModelUrl() != null) {
            framingParams.put("pose_model_url", resolveFile(opts.getPoseModelUrl(), false, rtx));
        }


        Map<String, Object> genParams = new HashMap<>();
        genParams.put("framing_ai_params", framingParams);
        return api.gen3DModel(opts.getName(), NodeType.ANIMATION.getValue(),
                genParams, null, modelUrl, "", "", rtx);
    }

    /**
     * Generates poses from reference images
     */
    public List<String> genPose(Object modelPath, List<?> inputImages, GenPoseOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenPoseOptions.create();
        }

        String modelUrl = resolveModelFile(modelPath, false, rtx);

        List<String> uploadedImages = new ArrayList<>();
        for (Object img : inputImages) {
            uploadedImages.add(resolveFile(img, false, rtx));
        }

        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.IMG_TO_POSE, null, rtx);

        Map<String, Object> params = new HashMap<>();
        params.put("algorithm_model", resolvedModel);
        params.put("output_model_format", opts.getOutputModelFormat().getValue());

        return api.batchGenPose(opts.getName(), modelUrl, uploadedImages, params, rtx);
    }

    /**
     * Removes the background of the given images and returns the processed images.
     * images 支持本地路径 / VISVISE 平台 COS URL / byte[] / File / InputStream，
     * 本地文件自动上传到当前账号的 COS 目录。
     * 同步接口，不创建模型资产；参数校验由服务端完成（图片 1~6 张）。
     *
     * <p>mode=ImageCutoutMode.BOX（3）时需通过 opts 指定 boxes 或 polygons（二者互斥）。</p>
     *
     * <p>示例（自动抠图）：</p>
     * <pre>
     * ImageCutoutResult result = client.imageCutout(
     *         Collections.singletonList("a.png"), ImageCutoutMode.DIRECT, null, rtx);
     * </pre>
     *
     * <p>示例（按多边形抠图）：</p>
     * <pre>
     * ImageCutoutOptions opts = ImageCutoutOptions.create().setPolygons(
     *         Collections.singletonList(new ImageCutoutPolygonGroup(0, null)
     *                 .setMaterialType("opaque")
     *                 .setMode("low_poly")
     *                 .setPolygons(Collections.singletonList(new ImageCutoutPolygon(
     *                         Arrays.asList(new ImageCutoutPoint(100d, 80d),
     *                                 new ImageCutoutPoint(900d, 80d),
     *                                 new ImageCutoutPoint(900d, 920d),
     *                                 new ImageCutoutPoint(100d, 920d)))))));
     * ImageCutoutResult result = client.imageCutout(
     *         Collections.singletonList("a.png"), ImageCutoutMode.BOX, opts, rtx);
     * </pre>
     */
    public ImageCutoutResult imageCutout(List<?> images, ImageCutoutMode mode,
                                         ImageCutoutOptions opts, String rtx) throws WeaverError {
        if (images == null || images.isEmpty()) {
            throw new WeaverError(-1, "image_cutout requires at least one image");
        }
        if (opts == null) {
            opts = ImageCutoutOptions.create();
        }

        List<String> uploadedImages = new ArrayList<>();
        for (Object image : images) {
            uploadedImages.add(resolveFile(image, false, rtx));
        }

        return api.imageCutout(uploadedImages, mode, opts.getBoxes(), opts.getPolygons(), rtx);
    }


    /**
     * Performs 2D segmentation (SSE streaming interface)
     *
     * <p>Note: the returned model id only guarantees the asset was pre-created, not that the
     * segmentation finished. If the SSE stream is interrupted (gateway idle read timeout,
     * server restart, ...), this returns before the "reply" event while the task keeps running
     * on the server — call {@code waitModel} to confirm the status before using it.
     */
    public String genSegment2D(String modelId360, GenSegment2DOptions opts, String rtx) throws WeaverError {
        if (opts == null) {
            opts = GenSegment2DOptions.create();
        }

        if ((modelId360 == null || modelId360.isEmpty()) && opts.getInputView() == null) {
            throw new WeaverError(-1, "gen_segment_2d requires either model_id_360 or input_view");
        }

        View resolvedView = null;
        if (opts.getInputView() != null) {
            resolvedView = new View();
            if (opts.getInputView().getMainView() != null && !opts.getInputView().getMainView().isEmpty()) {
                resolvedView.setMainView(resolveFile(opts.getInputView().getMainView(), false, rtx));
            }
            if (opts.getInputView().getBackView() != null && !opts.getInputView().getBackView().isEmpty()) {
                resolvedView.setBackView(resolveFile(opts.getInputView().getBackView(), false, rtx));
            }
            if (opts.getInputView().getLeftView() != null && !opts.getInputView().getLeftView().isEmpty()) {
                resolvedView.setLeftView(resolveFile(opts.getInputView().getLeftView(), false, rtx));
            }
            if (opts.getInputView().getRightView() != null && !opts.getInputView().getRightView().isEmpty()) {
                resolvedView.setRightView(resolveFile(opts.getInputView().getRightView(), false, rtx));
            }
            if (opts.getInputView().getTopView() != null && !opts.getInputView().getTopView().isEmpty()) {
                resolvedView.setTopView(resolveFile(opts.getInputView().getTopView(), false, rtx));
            }
            if (opts.getInputView().getBottomView() != null && !opts.getInputView().getBottomView().isEmpty()) {
                resolvedView.setBottomView(resolveFile(opts.getInputView().getBottomView(), false, rtx));
            }
        }

        String resolvedModel = resolveAlgorithmModel(opts.getAlgorithmModel(), NodeType.SEGMENT_2D, null, rtx);

        // 拆解 plan：本地 json 路径自动上传，COS URL 直接透传
        String resolvedPlan = null;
        if (opts.getDecompositionPlan() != null && !opts.getDecompositionPlan().isEmpty()) {
            resolvedPlan = resolveFile(opts.getDecompositionPlan(), false, rtx);
        }

        Integer splitType = opts.getSplitType() != null ? opts.getSplitType().getValue() : null;
        Integer granularity = opts.getGranularity() != null ? opts.getGranularity().getValue() : null;

        SSEIterator iter = api.initSegment(opts.getName(), resolvedModel, modelId360,
                resolvedView, splitType, granularity,
                opts.getPrompt(), opts.getSkip360Preprocess(), opts.getSkipRemoveBackground(),
                resolvedPlan, opts.getReadTimeout(), rtx);

        String newModelId = null;

        try {
            while (true) {
                SSEResult event = iter.next();
                if (event == null) {
                    break;
                }

                switch (event.getEvent()) {
                    case "pre_create":
                        if (event.getData() instanceof JsonObject) {
                            JsonObject data = (JsonObject) event.getData();
                            if (data.has("model_id") && !data.get("model_id").isJsonNull()) {
                                newModelId = data.get("model_id").getAsString();
                                logger.info("gen_segment_2d: pre_create model_id={}", newModelId);
                            }
                        }
                        break;
                    case "thinking":
                        if (event.getData() != null) {
                            String thinking = event.getData().toString();
                            logger.info("gen_segment_2d thinking: {}", thinking);
                            if (opts.getOnThinking() != null) {
                                opts.getOnThinking().onThinking(thinking);
                            }
                        }
                        break;
                    case "reply":
                        logger.info("gen_segment_2d: reply received, complete");
                        if (newModelId == null) {
                            throw ErrorFactory.newModelGenerationError(
                                    "2D segmentation did not return model_id", -1, "", "");
                        }
                        return newModelId;
                    case "error":
                        String msg = "";
                        int code = -1;
                        if (event.getData() instanceof JsonObject) {
                            JsonObject data = (JsonObject) event.getData();
                            if (data.has("msg") && !data.get("msg").isJsonNull()) {
                                msg = data.get("msg").getAsString();
                            }
                            if (data.has("code") && !data.get("code").isJsonNull()) {
                                code = data.get("code").getAsInt();
                            }
                        } else {
                            msg = event.getData().toString();
                        }
                        throw ErrorFactory.newModelGenerationError(
                                String.format("2D segmentation failed: %s", msg),
                                code, newModelId != null ? newModelId : "", "");
                }
            }
        } finally {
            try {
                iter.close();
            } catch (IOException e) {
                logger.warn("Failed to close SSE iterator", e);
            }
        }

        if (newModelId == null) {
            throw ErrorFactory.newModelGenerationError("2D segmentation did not return model_id", -1, "", "");
        }
        return newModelId;
    }

    // ════════════════════════════════════════════════════════════════════
    // 2D split re-edit operations
    // ════════════════════════════════════════════════════════════════════

    /**
     * Enters the segment state and specifies the component to split.
     */
    public OperatorResult beginSegment(String clientId, int componentLabel, SegmentViewType viewType, String rtx) throws WeaverError {
        return api.beginSegment(clientId, componentLabel, viewType, rtx);
    }

    /**
     * Marks the region to split out in the segment state (repeatable).
     */
    public OperatorResult segmentComponent(String clientId, SegmentViewType viewType, List<Pixel> addPixels, List<Pixel> removePixels, List<Rect> rects, String rtx) throws WeaverError {
        return api.segmentComponent(clientId, viewType, addPixels, removePixels, rects, rtx);
    }

    /**
     * Finalizes the current segmentation result.
     */
    public OperatorResult confirmSegment(String clientId, SegmentViewType viewType, String rtx) throws WeaverError {
        return api.confirmSegment(clientId, viewType, rtx);
    }

    /**
     * Cancels the current segmentation and reverts to the pre-segment state.
     */
    public OperatorResult cancelSegment(String clientId, SegmentViewType viewType, String rtx) throws WeaverError {
        return api.cancelSegment(clientId, viewType, rtx);
    }

    /**
     * Merges multiple components into one connected component.
     */
    public MultiViewSegmentResult mergeComponent(String clientId, List<Integer> componentLabels, SegmentViewType viewType, String rtx) throws WeaverError {
        return api.mergeComponent(clientId, componentLabels, viewType, rtx);
    }

    /**
     * Automatically merges all adjacent connected components.
     */
    public MultiViewSegmentResult autoMergeComponent(String clientId, String rtx) throws WeaverError {
        return api.autoMergeComponent(clientId, rtx);
    }

    /**
     * Adjusts a component boundary via a painted mask region.
     */
    public OperatorResult boundaryAdjust(String clientId, SegmentViewType viewType, int componentLabel, String paintMask, String rtx) throws WeaverError {
        return api.boundaryAdjust(clientId, viewType, componentLabel, paintMask, rtx);
    }

    /**
     * Renames a component, syncing across all views in the four-view stage.
     */
    public MultiViewSegmentResult renameComponent(String clientId, SegmentViewType viewType, int componentLabel, String newName, String rtx) throws WeaverError {
        return api.renameComponent(clientId, viewType, componentLabel, newName, rtx);
    }

    /**
     * Persists the current segmentation result as a standalone 2D split asset
     * (node_type=14). If algorithmModel is empty, the first available 2D split
     * model is auto-selected.
     */
    public ModelInfo saveSegment(String clientId, String name, String algorithmModel, String openedModelId, String rtx) throws WeaverError {
        String resolvedModel = resolveAlgorithmModel(algorithmModel, NodeType.SEGMENT_2D, null, rtx);
        return api.saveSegment(clientId, name, resolvedModel, openedModelId, rtx);
    }

    /**
     * Opens a saved 2D split asset for re-editing, returning a new client_id.
     */
    public MultiViewSegmentResult openSegment(String modelId, String rtx) throws WeaverError {
        return api.openSegment(modelId, rtx);
    }

    /**
     * Regenerates a model asset in place (2UV only, node_type=15 AUTO_LUV).
     * Regeneration overwrites in place and increments redo_count; no new model_id is returned.
     */
    public void regenerateModel(String modelId, Map<String, Object> params, String rtx) throws WeaverError {
        api.regenerateModel(modelId, params, rtx);
    }

    /**
     * Uploads a local file to COS and returns the COS URL
     */
    public String upload(String path, String filename, boolean isTemp, String rtx) throws WeaverError {
        return uploadFile(path, filename, isTemp, rtx);
    }

    /**
     * 裸模拆分：把原始模型中的指定部件替换为对应的裸模，输出合并后的模型。
     * originalPartMesh / refMesh 支持本地路径（自动上传到当前账号 COS 目录）、COS URL 或二进制内容。
     * 同步接口，服务端算法最长 5 分钟，请把客户端超时调大（建议 setTimeout(360)）。
     */
    public CondPartAutofitResult condPartAutofit(Object originalPartMesh,
                                                 Object refMesh,
                                                 Map<String, String> replacePartNames,
                                                 String rtx) throws WeaverError {
        String originalUrl = resolveFile(originalPartMesh, false, rtx);
        String refUrl = resolveFile(refMesh, false, rtx);
        return api.condPartAutofit(originalUrl, refUrl, replacePartNames, rtx);
    }

    /**
     * 模型自动合并：将拆分得到的多个部件 mesh 合并为一个完整模型（中模 / 高模）。
     * originalPartMesh 服务端要求为 .zip 结尾的部件 mesh 压缩包（本地路径自动上传）。
     * refMesh 可选，为空时只做部件合并，不使用参考模型补齐缺失部件。
     */
    public ModelAutoMergeResult modelAutoMerge(Object originalPartMesh,
                                               Object refMesh,
                                               boolean supportRotate,
                                               String rtx) throws WeaverError {
        String originalUrl = resolveFile(originalPartMesh, false, rtx);
        String refUrl = "";
        if (refMesh != null && !(refMesh instanceof String && ((String) refMesh).isEmpty())) {
            refUrl = resolveFile(refMesh, false, rtx);
        }
        return api.modelAutoMerge(originalUrl, refUrl, supportRotate, rtx);
    }

    // ════════════════════════════════════════════════════════════════════
    // Helper methods
    // ════════════════════════════════════════════════════════════════════

    private byte[] buildModelZip(Object source, Map<String, Object> jsonData) throws WeaverError {
        byte[] data;
        String srcFilename;

        if (source instanceof String) {
            String s = (String) source;
            if (!isLocalFile(s)) {
                throw new WeaverError(-1, String.format("model_path only accepts local file path or binary content, not COS URL: %s", s));
            }
            try {
                data = Files.readAllBytes(Paths.get(s));
                srcFilename = Paths.get(s).getFileName().toString();
            } catch (IOException e) {
                throw new WeaverError(-1, String.format("Failed to read file: %s", e.getMessage()));
            }
        } else if (source instanceof byte[]) {
            data = (byte[]) source;
            srcFilename = genRandomFilename(FileTypeUtil.sniffExtension(data, ".fbx"));
        } else if (source instanceof File) {
            try {
                data = Files.readAllBytes(((File) source).toPath());
                srcFilename = ((File) source).getName();
            } catch (IOException e) {
                throw new WeaverError(-1, String.format("Failed to read file: %s", e.getMessage()));
            }
        } else if (source instanceof InputStream) {
            try {
                data = toByteArray((InputStream) source);
                srcFilename = genRandomFilename(FileTypeUtil.sniffExtension(data, ".fbx"));
            } catch (IOException e) {
                throw new WeaverError(-1, String.format("Failed to read data: %s", e.getMessage()));
            }
        } else {
            throw new WeaverError(-1, "Unsupported model source type");
        }

        String jsonStr = new com.google.gson.Gson().toJson(jsonData);
        byte[] jsonBytes = jsonStr.getBytes();

        String stem = srcFilename.substring(0, srcFilename.lastIndexOf('.'));
        String jsonEntry = stem + ".json";

        Map<String, byte[]> newFiles = new HashMap<>();
        newFiles.put(srcFilename, data);
        newFiles.put(jsonEntry, jsonBytes);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (Map.Entry<String, byte[]> entry : newFiles.entrySet()) {
                ZipEntry zipEntry = new ZipEntry(entry.getKey());
                zos.putNextEntry(zipEntry);
                zos.write(entry.getValue());
                zos.closeEntry();
            }
        } catch (IOException e) {
            throw new WeaverError(-1, String.format("Failed to create zip: %s", e.getMessage()));
        }

        return baos.toByteArray();
    }

    private boolean isLocalFile(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }

        // 1. 先判断是否像 URL
        if (isUrl(s)) {
            return false;
        }

        // 2. 再判断是否是本地文件
        Path path = Paths.get(s);
        return Files.exists(path) && !Files.isDirectory(path);
    }

    private boolean isUrl(String s) {
        String lower = s.toLowerCase();
        return lower.startsWith("http://")
                || lower.startsWith("https://")
                || lower.startsWith("cos://");
    }
    private boolean isCosUrl(String s) {
        return s.startsWith("https://") && s.contains(".myqcloud.com") && s.contains(".cos.");
    }

    private boolean isZip(byte[] data) {
        return data.length >= 4 && data[0] == 0x50 && data[1] == 0x4B && data[2] == 0x03 && data[3] == 0x04;
    }

    public String genRandomFilename(String suffix) {
        if (!suffix.startsWith(".")) {
            suffix = "." + suffix;
        }
        return UUID.randomUUID().toString() + suffix;
    }

    private byte[] toByteArray(InputStream is) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[8192];
        int n;
        while ((n = is.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, n);
        }
        buffer.flush();
        return buffer.toByteArray();
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
