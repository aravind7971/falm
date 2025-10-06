#include <jni.h>
#include <vector>
#include <android/log.h>
#include <opencv2/opencv.hpp>

#define LOG_TAG "native-lib"
#define ALOG(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

using namespace cv;
using namespace std;

extern "C"
JNIEXPORT jbyteArray JNICALL
Java_com_flam_rd_NativeBridge_processFrame(JNIEnv *env, jclass clazz, jbyteArray nv21_, jint width, jint height) {
    jbyte *nv21 = env->GetByteArrayElements(nv21_, NULL);
    int size = width * height;
    // NV21 -> Mat YUV
    Mat yuv(height + height/2, width, CV_8UC1, (unsigned char *)nv21);
    Mat rgb;
    cvtColor(yuv, rgb, COLOR_YUV2RGBA_NV21);
    // convert to gray and Canny
    Mat gray;
    cvtColor(rgb, gray, COLOR_RGBA2GRAY);
    Mat edges;
    Canny(gray, edges, 80, 120);
    // convert edges to RGBA for display
    Mat out;
    cvtColor(edges, out, COLOR_GRAY2RGBA);
    // prepare byte array
    int outSize = out.total() * out.elemSize();
    jbyteArray ret = env->NewByteArray(outSize);
    env->SetByteArrayRegion(ret, 0, outSize, (jbyte*)out.data);
    env->ReleaseByteArrayElements(nv21_, nv21, 0);
    return ret;
}
