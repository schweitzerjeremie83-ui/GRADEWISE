package com.gradewise.app.vision

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.hypot

data class PhotoAnalysis(val title: String, val details: List<String>, val width: Int, val height: Int)

object CardPhotoAnalyzer {
    fun analyze(context: Context, uri: Uri): PhotoAnalysis {
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalArgumentException("Image illisible")
        val width = bitmap.width
        val height = bitmap.height
        if (width < 600 || height < 600) {
            bitmap.recycle()
            return PhotoAnalysis("Résolution insuffisante", listOf("Photo de " + width + " × " + height + " px : vise au moins 600 px sur chaque côté."), width, height)
        }
        if (!OpenCVLoader.initLocal()) { bitmap.recycle(); throw IllegalStateException("Initialisation du moteur OpenCV impossible") }
        val rgba = Mat(); val gray = Mat(); val blurred = Mat(); val laplacian = Mat(); val edges = Mat(); val hierarchy = Mat()
        val contours = ArrayList<MatOfPoint>()
        try {
            Utils.bitmapToMat(bitmap, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.GaussianBlur(gray, blurred, Size(3.0, 3.0), 0.0)
            Imgproc.Laplacian(blurred, laplacian, CvType.CV_64F)
            val mean = org.opencv.core.MatOfDouble(); val std = org.opencv.core.MatOfDouble()
            Core.meanStdDev(laplacian, mean, std)
            val blurVariance = std.toArray().firstOrNull()?.let { it * it } ?: 0.0
            val brightness = Core.mean(gray).`val`[0]
            Imgproc.Canny(blurred, edges, 55.0, 150.0)
            Imgproc.findContours(edges, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
            val imageArea = width.toDouble() * height.toDouble()
            var bestArea = 0.0; var bestRatio = 0.0
            for (contour in contours) {
                val curve = MatOfPoint2f(*contour.toArray())
                val perimeter = Imgproc.arcLength(curve, true)
                val approx = MatOfPoint2f()
                Imgproc.approxPolyDP(curve, approx, perimeter * 0.025, true)
                val points = approx.toArray()
                val area = Imgproc.contourArea(contour)
                if (points.size == 4 && Imgproc.isContourConvex(MatOfPoint(*points)) && area > imageArea * 0.12 && area > bestArea) {
                    val sides = points.indices.map { i ->
                        val a = points[i]; val b = points[(i + 1) % points.size]
                        hypot(a.x - b.x, a.y - b.y)
                    }.sorted()
                    val ratio = ((sides[0] + sides[1]) / 2.0) / ((sides[2] + sides[3]) / 2.0)
                    if (ratio in 0.58..0.86) { bestArea = area; bestRatio = ratio }
                }
                curve.release(); approx.release()
            }
            val details = mutableListOf<String>()
            details += "Résolution : " + width + " × " + height + " px"
            details += when { blurVariance < 35.0 -> "Netteté faible : reprends la photo sans bouger."; blurVariance < 100.0 -> "Netteté moyenne : les micro-défauts seront difficiles à voir."; else -> "Netteté : niveau exploitable pour une analyse visuelle." }
            details += when { brightness < 45.0 -> "Photo trop sombre : augmente l’éclairage."; brightness > 215.0 -> "Photo surexposée : réduis les reflets et l’exposition."; else -> "Exposition globale : acceptable." }
            val detected = bestArea > 0.0
            if (detected) {
                details += "Contour quadrilatère compatible avec une carte détecté."
                details += "Rapport largeur/hauteur estimé : " + String.format(java.util.Locale.US, "%.3f", bestRatio)
                details += "Cette mesure décrit le contour externe, pas le centrage des bordures imprimées."
            } else details += "Aucun contour de carte suffisamment net détecté. Place la carte à plat sur un fond contrasté."
            val usable = blurVariance >= 35.0 && brightness in 45.0..215.0 && detected
            return PhotoAnalysis(if (usable) "Photo analysable" else "Photo à améliorer", details, width, height)
        } finally {
            bitmap.recycle(); rgba.release(); gray.release(); blurred.release(); laplacian.release(); edges.release(); hierarchy.release()
            contours.forEach { it.release() }
        }
    }
}