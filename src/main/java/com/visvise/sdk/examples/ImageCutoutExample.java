package com.visvise.sdk.examples;

import com.visvise.sdk.VisviseClient;
import com.visvise.sdk.enums.Environment;
import com.visvise.sdk.enums.ImageCutoutMode;
import com.visvise.sdk.exceptions.WeaverError;
import com.visvise.sdk.models.ImageCutoutPoint;
import com.visvise.sdk.models.ImageCutoutPolygon;
import com.visvise.sdk.models.ImageCutoutPolygonGroup;
import com.visvise.sdk.models.ImageCutoutResult;
import com.visvise.sdk.options.ClientOptions;
import com.visvise.sdk.options.ImageCutoutOptions;

import java.util.Arrays;
import java.util.Collections;

/**
 * Example: image_cutout —— 图片抠图
 *
 * 对输入图片抠图，支持自动抠图（透明底）、自动抠图（纯色底）、自定义区域抠图（框 / 多边形）三种模式。
 * 同步接口，不创建模型资产，直接返回处理后图片的 COS URL。
 */
public class ImageCutoutExample {

    // 从环境变量读取鉴权信息
    static final String APP_ID     = "vsa_6b674d783b0ad99f";
    static final String SECRET_KEY = "vss_2e4c473fb25ba48253ea4b99474d0b339599beac63aa3443";
    static final String RTX        = "hc";
    static final String ENV        =  "test";

    // 素材路径（请替换为实际文件路径）
    static final String ASSETS    = "src/test/resources/assets";
    static final String MAIN_VIEW = ASSETS + "/main_view.png";

    public static void main(String[] args) throws WeaverError {
        Environment env = "dev".equals(ENV) ? Environment.DEV : "test".equals(ENV) ? Environment.TEST : Environment.PROD;
        VisviseClient client = new VisviseClient(APP_ID, SECRET_KEY,
                ClientOptions.create().setEnv(env).setTimeout(5*60000));

        System.out.println("[image_cutout] 开始抠图，输入图片：" + MAIN_VIEW);

        // 1) 自动抠图（透明底）
        ImageCutoutResult result = client.imageCutout(
                Collections.singletonList(MAIN_VIEW),
                ImageCutoutMode.DIRECT,
                null,
                RTX);

        if (result == null || result.getImageList() == null) {
            System.out.println("[image_cutout] 未返回结果");
            return;
        }
        System.out.println("[image_cutout] 抠图完成");
        for (String url : result.getImageList()) {
            System.out.println("  " + url);
        }

        // 2) 自定义区域抠图（多边形）
        ImageCutoutPolygon polygon = new ImageCutoutPolygon(Arrays.asList(
                new ImageCutoutPoint(100d, 80d),
                new ImageCutoutPoint(900d, 80d),
                new ImageCutoutPoint(900d, 920d),
                new ImageCutoutPoint(100d, 920d)));
        ImageCutoutPolygonGroup group = new ImageCutoutPolygonGroup(0, Collections.singletonList(polygon))
                .setMaterialType("opaque")
                .setMode("low_poly");

        ImageCutoutOptions opts = ImageCutoutOptions.create()
                .setPolygons(Collections.singletonList(group));

        ImageCutoutResult polygonResult = client.imageCutout(
                Collections.singletonList(MAIN_VIEW),
                ImageCutoutMode.BOX,
                opts,
                RTX);
        if (polygonResult != null && polygonResult.getImageList() != null) {
            System.out.println("[image_cutout] 多边形抠图完成");
            for (String url : polygonResult.getImageList()) {
                System.out.println("  " + url);
            }
        }
    }
}
