package com.visvise.sdk.api;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.visvise.sdk.enums.ImageCutoutMode;
import com.visvise.sdk.enums.SegmentViewType;
import com.visvise.sdk.enums.StyleType;
import com.visvise.sdk.exceptions.WeaverError;
import com.visvise.sdk.http.HTTPClient;
import com.visvise.sdk.http.SSEIterator;
import com.visvise.sdk.models.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * VisviseAPI provides atomic API methods
 */
public class VisviseAPI {
    private static final Gson gson = new Gson();
    private final HTTPClient http;

    public VisviseAPI(HTTPClient httpClient) {
        this.http = httpClient;
    }

    /**
     * Retrieves COS temporary credentials for direct file upload
     */
    public GetCosCredResult getCosCred(boolean isTemp, boolean isPublic, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        if (isTemp) {
            body.put("is_temp", true);
        }
        if (isPublic) {
            body.put("is_public", true);
        }

        Object data = http.post("openapi/weaver/resource/get_cos_cred", body, rtx);
        if (data == null) {
            return null;
        }

        return parseCosCredResult(data);
    }

    private GetCosCredResult parseCosCredResult(Object data) {
        if (!(data instanceof JsonObject)) {
            return null;
        }
        JsonObject m = (JsonObject) data;
        GetCosCredResult result = new GetCosCredResult();

        if (m.has("start_time") && !m.get("start_time").isJsonNull()) {
            result.setStartTime(m.get("start_time").getAsLong());
        }
        if (m.has("expired_time") && !m.get("expired_time").isJsonNull()) {
            result.setExpiredTime(m.get("expired_time").getAsLong());
        }
        if (m.has("bucket") && !m.get("bucket").isJsonNull()) {
            result.setBucket(m.get("bucket").getAsString());
        }
        if (m.has("region") && !m.get("region").isJsonNull()) {
            result.setRegion(m.get("region").getAsString());
        }
        if (m.has("path_prefix") && !m.get("path_prefix").isJsonNull()) {
            result.setPathPrefix(m.get("path_prefix").getAsString());
        }
        if (m.has("cred") && !m.get("cred").isJsonNull()) {
            JsonObject credJson = m.getAsJsonObject("cred");
            CosCred cred = new CosCred();
            if (credJson.has("tmp_secret_id") && !credJson.get("tmp_secret_id").isJsonNull()) {
                cred.setTmpSecretId(credJson.get("tmp_secret_id").getAsString());
            }
            if (credJson.has("tmp_secret_key") && !credJson.get("tmp_secret_key").isJsonNull()) {
                cred.setTmpSecretKey(credJson.get("tmp_secret_key").getAsString());
            }
            if (credJson.has("session_token") && !credJson.get("session_token").isJsonNull()) {
                cred.setSessionToken(credJson.get("session_token").getAsString());
            }
            result.setCred(cred);
        }
        return result;
    }

    /**
     * Retrieves the remaining generation count for the current API key
     */
    public UserQuota getUserQuota(String rtx) throws WeaverError {
        Object data = http.post("openapi/weaver/resource/get_user_quota", new HashMap<>(), rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }
        JsonObject m = (JsonObject) data;
        UserQuota quota = new UserQuota();
        if (m.has("model_quota") && !m.get("model_quota").isJsonNull()) {
            quota.setModelQuota(m.get("model_quota").getAsInt());
        }
        if (m.has("animation_quota") && !m.get("animation_quota").isJsonNull()) {
            quota.setAnimationQuota(m.get("animation_quota").getAsInt());
        }
        if (m.has("server_ts") && !m.get("server_ts").isJsonNull()) {
            quota.setServerTs(m.get("server_ts").getAsLong());
        }
        if (m.has("image_processing_quota") && !m.get("image_processing_quota").isJsonNull()) {
            quota.setImageProcessingQuota(m.get("image_processing_quota").getAsInt());
        }
        return quota;
    }

    /**
     * Creates a 3D generation task (async).
     * parentModelId 用于两段式重拓扑：指向第一段「重拓扑-连通体」资产（node_type=19）的 model_id。
     */
    public List<String> gen3DModel(Gen3DModelRequest req, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("name", req.getName());
        body.put("node_type", req.getNodeType());
        body.put("params", req.getParams());

        if (req.getParentModelId() != null && !req.getParentModelId().isEmpty()) {
            body.put("parent_model_id", req.getParentModelId());
        }
        if (req.getInputView() != null) {
            body.put("input_view", req.getInputView().toMap());
        }
        if (req.getInputModel() != null && !req.getInputModel().isEmpty()) {
            body.put("input_model", req.getInputModel());
        }
        if (req.getInputModelFormat() != null && !req.getInputModelFormat().isEmpty()) {
            body.put("input_model_format", req.getInputModelFormat());
        }
        if (req.getInputVideo() != null && !req.getInputVideo().isEmpty()) {
            body.put("input_video", req.getInputVideo());
        }

        Object data = http.post("openapi/weaver/resource/gen_3d_model", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }

        JsonObject m = (JsonObject) data;
        if (m.has("model_ids") && !m.get("model_ids").isJsonNull()) {
            JsonArray modelIds = m.getAsJsonArray("model_ids");
            List<String> result = new ArrayList<>();
            for (JsonElement id : modelIds) {
                result.add(id.getAsString());
            }
            return result;
        }
        return null;
    }

    /**
     * Creates a 3D generation task (async).
     * Legacy overload: does not support parent_model_id.
     */
    public List<String> gen3DModel(
            String name,
            int nodeType,
            Map<String, Object> params,
            View inputView,
            String inputModel,
            String inputModelFormat,
            String inputVideo,
            String rtx) throws WeaverError {

        Gen3DModelRequest req = new Gen3DModelRequest();
        req.setName(name);
        req.setNodeType(nodeType);
        req.setParams(params);
        req.setInputView(inputView);
        req.setInputModel(inputModel);
        req.setInputModelFormat(inputModelFormat);
        req.setInputVideo(inputVideo);
        return gen3DModel(req, rtx);
    }

    /**
     * 保存前端编辑后的连通体产物为新的 rtp-连通体资产（node_type=19）。
     * 同步接口：调用成功后即创建一个生成成功（status=3）的模型资产，并返回新的 model_id，无需轮询。
     * modelId 为第一段（连通体分组）资产 ID；
     * outputModel 为前端回传的连通体产物 zip 包 COS 地址（需位于调用账号自己的 COS 目录下）；
     * name 为新资产名称。
     */
    public SaveRTPConnectedResult saveRTPConnected(String modelId, String outputModel, String name, String rtx)
            throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("model_id", modelId);
        body.put("output_model", outputModel);
        body.put("name", name);

        Object data = http.post("openapi/weaver/resource/save_rtp_connected", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }
        return gson.fromJson((JsonElement) data, SaveRTPConnectedResult.class);
    }

    /**
     * Generates multi-view images from a single image (async)
     */
    public String genMultiViews(String name, View inputView, Map<String, Object> params, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("input_view", inputView.toMap());
        body.put("params", params);

        Object data = http.post("openapi/weaver/resource/gen_multi_views", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }

        JsonObject m = (JsonObject) data;
        if (m.has("model_id") && !m.get("model_id").isJsonNull()) {
            return m.get("model_id").getAsString();
        }
        return null;
    }

    /**
     * Retrieves the model asset list
     */
    public ModelListResult getModelList(
            List<String> modelIdList,
            List<Integer> nodeTypeList,
            List<Integer> statusList,
            String keyword,
            int limit,
            int page,
            Long lastTs,
            List<Integer> modelTypeList,
            Sorter sorter,
            String rtx) throws WeaverError {

        Map<String, Object> body = new HashMap<>();
        body.put("limit", limit);
        body.put("page", page);

        if (modelIdList != null && !modelIdList.isEmpty()) {
            body.put("model_id_list", modelIdList);
        }
        if (nodeTypeList != null && !nodeTypeList.isEmpty()) {
            body.put("node_type_list", nodeTypeList);
        }
        if (statusList != null && !statusList.isEmpty()) {
            body.put("status_list", statusList);
        }
        if (keyword != null && !keyword.isEmpty()) {
            body.put("keyword", keyword);
        }
        if (modelTypeList != null && !modelTypeList.isEmpty()) {
            body.put("model_type_list", modelTypeList);
        }
        if (lastTs != null && lastTs > 0) {
            body.put("last_ts", lastTs);
        }
        if (sorter != null && sorter.getName() != null && !sorter.getName().isEmpty()) {
            body.put("sorter", sorter);
        }

        Object data = http.post("openapi/weaver/resource/get_model_list", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return new ModelListResult(new ArrayList<>(), 0);
        }

        JsonObject m = (JsonObject) data;
        List<ModelInfo> models = new ArrayList<>();
        int totalCount = 0;

        if (m.has("model_list") && !m.get("model_list").isJsonNull()) {
            JsonArray modelList = m.getAsJsonArray("model_list");
            for (JsonElement element : modelList) {
                models.add(gson.fromJson(element, ModelInfo.class));
            }
        }
        if (m.has("total_count") && !m.get("total_count").isJsonNull()) {
            totalCount = m.get("total_count").getAsInt();
        }

        return new ModelListResult(models, totalCount);
    }

    /**
     * Retrieves the list of algorithm models for a given node type
     */
    public List<String> listAlgorithmModel(int nodeType, Integer subType, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("node_type", nodeType);
        if (subType != null) {
            body.put("type", subType);
        }

        Object data = http.post("openapi/weaver/resource/list_algorithm_model", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }

        JsonObject m = (JsonObject) data;
        if (m.has("model_list") && !m.get("model_list").isJsonNull()) {
            JsonArray modelList = m.getAsJsonArray("model_list");
            List<String> result = new ArrayList<>();
            for (JsonElement model : modelList) {
                result.add(model.getAsString());
            }
            return result;
        }
        return null;
    }

    /**
     * Generates a signed download URL for a model asset
     */
    public String downloadModel(String modelId, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("model_id", modelId);

        Object data = http.post("openapi/weaver/resource/download_model", body, rtx);
        if (data != null && !(data instanceof JsonNull)) {
            return data.toString();
        }
        return null;
    }

    /**
     * Deletes a single model asset
     */
    public void deleteModel(String modelId, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("model_id", modelId);
        http.post("openapi/weaver/resource/delete_model", body, rtx);
    }

    /**
     * Batch deletes model assets
     */
    public void batchDeleteModel(List<String> modelIds, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("model_ids", modelIds);
        http.post("openapi/weaver/resource/batch_delete_model", body, rtx);
    }

    /**
     * Removes the background from an image
     */
    public String removeBackground(String imageUrl, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("image_url", imageUrl);

        Object data = http.post("openapi/weaver/resource/remove_background", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }

        JsonObject m = (JsonObject) data;
        if (m.has("image_url") && !m.get("image_url").isJsonNull()) {
            return m.get("image_url").getAsString();
        }
        return null;
    }

    /**
     * Removes the background of the given images and returns the processed images.
     * 同步接口，不创建模型资产；imageList 为待抠图图片的 COS URL 数组（1~6 张）。
     * mode=ImageCutoutMode.BOX（3）时服务端要求传入 boxes 或 polygons，二者互斥。
     * 需要传入本地图片时，请使用 {@link com.visvise.sdk.VisviseClient#imageCutout}，
     * 由 SDK 自动上传到当前账号的 COS 目录。
     */
    public ImageCutoutResult imageCutout(List<String> imageList, ImageCutoutMode mode,
                                         List<ImageCutoutBoxGroup> boxes,
                                         List<ImageCutoutPolygonGroup> polygons,
                                         String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("image_list", imageList);
        body.put("mode", mode != null ? mode.getValue() : 0);
        if (boxes != null && !boxes.isEmpty()) {
            body.put("boxes", boxes);
        }
        if (polygons != null && !polygons.isEmpty()) {
            body.put("polygons", polygons);
        }


        Object data = http.post("openapi/weaver/resource/image_cutout", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }

        JsonObject m = (JsonObject) data;
        ImageCutoutResult result = new ImageCutoutResult();
        if (m.has("background_color") && !m.get("background_color").isJsonNull()) {
            result.setBackgroundColor(m.get("background_color").getAsString());
        }
        if (m.has("image_list") && !m.get("image_list").isJsonNull()) {
            JsonArray array = m.getAsJsonArray("image_list");
            List<String> images = new ArrayList<>();
            for (JsonElement element : array) {
                images.add(element.getAsString());
            }
            result.setImageList(images);
        }
        return result;
    }

    /**
     * Stylizes an input image and returns a 24-hour signed COS download URL.
     * Preserve every query parameter when passing the result to {@link #genPreprocess}.
     */
    public String styleTransfer(String inputView, StyleType styleType, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("input_view", inputView);
        body.put("style_type", styleType.getValue());

        Object data = http.post("openapi/weaver/resource/style_transfer", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }

        JsonObject m = (JsonObject) data;
        if (m.has("result_image") && !m.get("result_image").isJsonNull()) {
            return m.get("result_image").getAsString();
        }
        return null;
    }

    /**
     * Automatically removes surface patterns and returns a 24-hour signed COS download URL.
     * Preserve every query parameter when passing the result to {@link #genPreprocess}.
     */
    public String patterAutoRemove(String inputView, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("input_view", inputView);

        Object data = http.post("openapi/weaver/resource/patter_auto_remove", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }

        JsonObject m = (JsonObject) data;
        if (m.has("result_image") && !m.get("result_image").isJsonNull()) {
            return m.get("result_image").getAsString();
        }
        return null;
    }



    /**
     * Saves a processed image as a 2D preprocess model asset.
     */
    public String genPreprocess(
            String name,
            String inputView,
            Map<String, Object> params,
            String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("input_view", inputView);
        if (params != null) {
            body.putAll(params);
        }

        Object data = http.post("openapi/weaver/resource/gen_preprocess", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }
        JsonObject m = (JsonObject) data;
        if (m.has("model_id") && !m.get("model_id").isJsonNull()) {
            return m.get("model_id").getAsString();
        }
        return null;
    }



    /**
     * Batch generates poses from images (async)
     */
    public List<String> batchGenPose(
            String name,
            String inputModel,
            List<String> inputImages,
            Map<String, Object> params,
            String rtx) throws WeaverError {

        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("input_model", inputModel);
        body.put("input_images", inputImages);
        body.put("params", params);

        Object data = http.post("openapi/weaver/resource/batch_gen_pose", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }

        JsonObject m = (JsonObject) data;
        if (m.has("model_ids") && !m.get("model_ids").isJsonNull()) {
            JsonArray modelIds = m.getAsJsonArray("model_ids");
            List<String> result = new ArrayList<>();
            for (JsonElement id : modelIds) {
                result.add(id.getAsString());
            }
            return result;
        }
        return null;
    }

    /**
     * Retrieves the text-to-motion prompt demo list
     */
    public List<String> getText2MotionPromptList(String language, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("language", language);

        Object data = http.post("openapi/weaver/demo/get_text2motion_prompt_list", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }

        JsonObject m = (JsonObject) data;
        if (m.has("prompt_list") && !m.get("prompt_list").isJsonNull()) {
            JsonArray promptList = m.getAsJsonArray("prompt_list");
            List<String> result = new ArrayList<>();
            for (JsonElement p : promptList) {
                result.add(p.getAsString());
            }
            return result;
        }
        return null;
    }

    /**
     * Initializes 2D segmentation (SSE streaming interface)
     */
    public SSEIterator initSegment(
            String name,
            String algorithmModel,
            String modelId,
            View inputView,
            Integer splitType,
            Integer granularity,
            String prompt,
            int readTimeout,
            String rtx) throws WeaverError {
        return initSegment(name, algorithmModel, modelId, inputView, splitType, granularity,
                prompt, null, null, null, readTimeout, rtx);
    }

    /**
     * Initializes 2D segmentation (SSE streaming interface) with the full parameter set.
     *
     * @param skip360Preprocess    skip the 360 preprocess and split input_view directly
     * @param skipRemoveBackground skip background removal (only effective when skip360Preprocess=true);
     *                             when true the raw input images are sent to the algorithm as-is
     * @param decompositionPlan    COS URL of the decomposition plan json; empty means not sent
     */
    public SSEIterator initSegment(
            String name,
            String algorithmModel,
            String modelId,
            View inputView,
            Integer splitType,
            Integer granularity,
            String prompt,
            Boolean skip360Preprocess,
            Boolean skipRemoveBackground,
            String decompositionPlan,
            int readTimeout,
            String rtx) throws WeaverError {

        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("algorithm_model", algorithmModel);

        if (modelId != null && !modelId.isEmpty()) {
            body.put("model_id", modelId);
        }
        if (inputView != null) {
            body.put("input_view", inputView.toMap());
        }
        if (splitType != null) {
            body.put("split_type", splitType);
        }
        if (granularity != null) {
            body.put("granularity", granularity);
        }
        if (prompt != null && !prompt.isEmpty()) {
            body.put("prompt", prompt);
        }
        if (skip360Preprocess != null) {
            body.put("skip_360_preprocess", skip360Preprocess);
        }
        if (skipRemoveBackground != null) {
            body.put("skip_remove_background", skipRemoveBackground);
        }
        if (decompositionPlan != null && !decompositionPlan.isEmpty()) {
            body.put("decomposition_plan", decompositionPlan);
        }

        return http.postSSE("openapi/weaver/component/init_segment", body, readTimeout, rtx);
    }

    /**
     * Enters the segment state and specifies the component to split.
     */
    public OperatorResult beginSegment(String clientId, int componentLabel, SegmentViewType viewType, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("client_id", clientId);
        body.put("view_type", viewType.getValue());
        body.put("component_label", componentLabel);

        Object data = http.post("openapi/weaver/component/begin_segment", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, OperatorResult.class);
    }

    /**
     * Marks the region to split out in the segment state (repeatable).
     * add_pixels / remove_pixels / rects jointly define the split region.
     */
    public OperatorResult segmentComponent(String clientId, SegmentViewType viewType, List<Pixel> addPixels, List<Pixel> removePixels, List<Rect> rects, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("client_id", clientId);
        body.put("view_type", viewType.getValue());
        if (addPixels != null && !addPixels.isEmpty()) {
            body.put("add_pixels", addPixels);
        }
        if (removePixels != null && !removePixels.isEmpty()) {
            body.put("remove_pixels", removePixels);
        }
        if (rects != null && !rects.isEmpty()) {
            body.put("rects", rects);
        }

        Object data = http.post("openapi/weaver/component/segment", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, OperatorResult.class);
    }

    /**
     * Finalizes the current segmentation result.
     */
    public OperatorResult confirmSegment(String clientId, SegmentViewType viewType, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("client_id", clientId);
        body.put("view_type", viewType.getValue());

        Object data = http.post("openapi/weaver/component/confirm_segment", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, OperatorResult.class);
    }

    /**
     * Cancels the current segmentation and reverts to the pre-segment state.
     */
    public OperatorResult cancelSegment(String clientId, SegmentViewType viewType, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("client_id", clientId);
        body.put("view_type", viewType.getValue());

        Object data = http.post("openapi/weaver/component/cancel_segment", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, OperatorResult.class);
    }

    /**
     * Merges multiple components into one connected component.
     */
    public MultiViewSegmentResult mergeComponent(String clientId, List<Integer> componentLabels, SegmentViewType viewType, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("client_id", clientId);
        body.put("component_labels", componentLabels);
        body.put("view_type", viewType.getValue());

        Object data = http.post("openapi/weaver/component/merge", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, MultiViewSegmentResult.class);
    }

    /**
     * Automatically merges all adjacent connected components.
     */
    public MultiViewSegmentResult autoMergeComponent(String clientId, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("client_id", clientId);

        Object data = http.post("openapi/weaver/component/auto_merge", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, MultiViewSegmentResult.class);
    }

    /**
     * Adjusts a component boundary via a painted mask region.
     */
    public OperatorResult boundaryAdjust(String clientId, SegmentViewType viewType, int componentLabel, String paintMask, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("client_id", clientId);
        body.put("view_type", viewType.getValue());
        body.put("paint_mask", paintMask);
        body.put("component_label", componentLabel);

        Object data = http.post("openapi/weaver/component/boundary_adjust", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, OperatorResult.class);
    }

    /**
     * Renames a component, syncing across all views in the four-view stage.
     */
    public MultiViewSegmentResult renameComponent(String clientId, SegmentViewType viewType, int componentLabel, String newName, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("client_id", clientId);
        body.put("view_type", viewType.getValue());
        body.put("component_label", componentLabel);
        body.put("new_name", newName);

        Object data = http.post("openapi/weaver/component/part_rename", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, MultiViewSegmentResult.class);
    }

    /**
     * Persists the current segmentation result as a standalone 2D split asset (node_type=14).
     */
    public ModelInfo saveSegment(String clientId, String name, String algorithmModel, String openedModelId, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("client_id", clientId);
        body.put("name", name);
        body.put("algorithm_model", algorithmModel);
        if (openedModelId != null && !openedModelId.isEmpty()) {
            body.put("opened_model_id", openedModelId);
        }

        Object data = http.post("openapi/weaver/component/save_segment", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, ModelInfo.class);
    }

    /**
     * Opens a saved 2D split asset for re-editing, returning a new client_id.
     */
    public MultiViewSegmentResult openSegment(String modelId, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("model_id", modelId);

        Object data = http.post("openapi/weaver/component/open_segment", body, rtx);
        if (data == null) {
            return null;
        }
        return gson.fromJson((JsonElement) data, MultiViewSegmentResult.class);
    }

    /**
     * 裸模拆分：将原始模型中的指定部件替换为对应的裸模，并输出合并后的模型。
     * 同步接口，不创建模型资产；服务端算法最长执行 5 分钟，客户端超时需放大（建议 >= 300 秒）。
     */
    public CondPartAutofitResult condPartAutofit(String originalPartMeshPath,
                                                 String refMeshPath,
                                                 Map<String, String> replacePartNames,
                                                 String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("original_part_mesh_path", originalPartMeshPath);
        body.put("ref_mesh_path", refMeshPath);
        if (replacePartNames != null && !replacePartNames.isEmpty()) {
            body.put("replace_part_names", replacePartNames);
        }

        Object data = http.post("openapi/weaver/resource/cond_part_autofit", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }
        return gson.fromJson((JsonElement) data, CondPartAutofitResult.class);
    }

    /**
     * 模型自动合并：将拆分得到的多个部件 mesh 合并为一个完整模型，
     * 并可使用参考模型补齐原始部件包中缺失的部件。同步接口，不创建模型资产。
     * originalPartMeshPath 服务端要求为 .zip 结尾的部件 mesh 压缩包路径。
     */
    public ModelAutoMergeResult modelAutoMerge(String originalPartMeshPath,
                                               String refMeshPath,
                                               boolean supportRotate,
                                               String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("original_part_mesh_path", originalPartMeshPath);
        body.put("support_rotate", supportRotate);
        if (refMeshPath != null && !refMeshPath.isEmpty()) {
            body.put("ref_mesh_path", refMeshPath);
        }

        Object data = http.post("openapi/weaver/model_auto_merge", body, rtx);
        if (data == null || !(data instanceof JsonObject)) {
            return null;
        }
        return gson.fromJson((JsonElement) data, ModelAutoMergeResult.class);
    }

    /**
     * Regenerates a model asset in place.
     * Only 2UV assets (node_type=15, AUTO_LUV) are supported; other node types
     * will be rejected by the server. Regeneration does not return a new model_id —
     * it overwrites in place and increments redo_count.
     */
    public void regenerateModel(String modelId, Map<String, Object> params, String rtx) throws WeaverError {
        Map<String, Object> body = new HashMap<>();
        body.put("model_id", modelId);
        if (params != null) {
            body.put("params", params);
        }

        http.post("openapi/weaver/resource/regenerate_model", body, rtx);
    }

    /**
     * Result wrapper for model list queries
     */
    public static class ModelListResult {
        private final List<ModelInfo> models;
        private final int totalCount;

        public ModelListResult(List<ModelInfo> models, int totalCount) {
            this.models = models;
            this.totalCount = totalCount;
        }

        public List<ModelInfo> getModels() {
            return models;
        }

        public int getTotalCount() {
            return totalCount;
        }
    }
}
