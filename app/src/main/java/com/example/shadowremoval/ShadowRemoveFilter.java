package com.example.shadowremoval;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

import org.opencv.android.Utils;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * ShadowRemoveFilter
 * ──────────────────
 * Thuật toán xóa bóng đổ từ hint của lab:
 *
 *  1. Chuyển ảnh sang HSV
 *  2. Tách kênh V (Value/Brightness)
 *  3. Với mỗi kênh V:
 *     a. Dilate (làm rộng vùng sáng) với kernel 7×7
 *     b. MedianBlur (làm mờ) ksize=21
 *     c. absdiff (lấy hiệu tuyệt đối)
 *     d. bitwise_not (đảo ngược)
 *     e. normalize về 0–255
 *  4. Merge lại H, S, V_processed
 *  5. Chuyển ngược HSV → BGR → Bitmap
 */
public class ShadowRemoveFilter {

    public interface MyCallBack<T> {
        void onComplete(T result);
    }

    private static final Executor executor = Executors.newSingleThreadExecutor();
    private static final Handler  handler  = new Handler(Looper.getMainLooper());

    /**
     * Xử lý ảnh xóa bóng đổ trên background thread,
     * trả kết quả Bitmap về UI thread qua callback.
     */
    public static void getShadowFilteredImage(final Bitmap bitmap,
                                               final MyCallBack<Bitmap> callBack) {
        executor.execute(() -> {
            // ── Bước 1: Bitmap → Mat BGR ───────────────────────
            Mat srcArry = new Mat(bitmap.getHeight(), bitmap.getWidth(), CvType.CV_8UC1);
            Utils.bitmapToMat(bitmap, srcArry);

            // ── Bước 2: BGR → HSV ──────────────────────────────
            Imgproc.cvtColor(srcArry, srcArry, Imgproc.COLOR_BGR2HSV);

            // ── Bước 3: Tách kênh ──────────────────────────────
            List<Mat> bgrPlanes = new ArrayList<>();
            List<Mat> list      = new ArrayList<>();
            List<Mat> result    = new ArrayList<>();

            Core.split(srcArry, bgrPlanes);

            // Kênh V (index 2) đưa vào list để xử lý
            list.add(bgrPlanes.get(2));

            // Kênh H và S giữ nguyên trong result
            result.add(bgrPlanes.get(0)); // H
            result.add(bgrPlanes.get(1)); // S

            // ── Bước 4: Xử lý kênh V ──────────────────────────
            for (Mat mat : list) {
                // a. Dilate với kernel 7×7
                Mat dilated_img = new Mat();
                Mat kernel = Mat.ones(7, 7, CvType.CV_32F);
                Imgproc.dilate(mat, dilated_img, kernel);

                // b. MedianBlur ksize=21
                Imgproc.medianBlur(dilated_img, dilated_img, 21);

                // c. absdiff (hiệu tuyệt đối giữa gốc và dilated)
                Mat diff = new Mat();
                Core.absdiff(mat, dilated_img, diff);

                // d. bitwise_not (đảo ngược)
                Core.bitwise_not(diff, diff);

                // e. normalize về 0–255
                Mat norm = diff.clone();
                Core.normalize(diff, norm, 0, 255, Core.NORM_MINMAX, CvType.CV_8UC1);

                // Thêm kênh V đã xử lý vào result
                result.add(norm);

                dilated_img.release();
                diff.release();
            }

            // ── Bước 5: Merge + HSV → BGR → Bitmap ────────────
            Mat result_norm = new Mat();
            Core.merge(result, result_norm);
            Imgproc.cvtColor(result_norm, result_norm, Imgproc.COLOR_HSV2BGR);

            final Bitmap res_ult = Bitmap.createBitmap(
                    srcArry.cols(), srcArry.rows(), Bitmap.Config.ARGB_8888);
            Utils.matToBitmap(result_norm, res_ult);

            // Giải phóng bộ nhớ
            srcArry.release();
            result_norm.release();
            for (Mat m : bgrPlanes) m.release();
            for (Mat m : result)    m.release();

            // Trả kết quả về UI thread
            handler.post(() -> callBack.onComplete(res_ult));
        });
    }
}
