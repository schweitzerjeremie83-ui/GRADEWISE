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
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.hypot

data class CenteringMeasurement(
    val leftPercent: Double, val rightPercent: Double,
    val topPercent: Double, val bottomPercent: Double,
    val leftRightRatio: String, val topBottomRatio: String
)
data class PhotoAnalysis(
    val title: String, val details: List<String>, val width: Int, val height: Int,
    val centering: CenteringMeasurement? = null
)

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
        if (!OpenCVLoader.initLocal()) {
            bitmap.recycle()
            throw IllegalStateException("Initialisation du moteur OpenCV impossible")
        }
        val rgba = Mat(); val gray = Mat(); val blurred = Mat(); val laplacian = Mat()
        val edges = Mat(); val hierarchy = Mat()
        val contours = ArrayList<MatOfPoint>()
        try {
            Utils.bitmapToMat(bitmap, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.GaussianBlur(gray, blurred, Size(3.0, 3.0), 0.0)
            Imgproc.Laplacian(blurred, laplacian, CvType.CV_64F)
            val mean = org.opencv.core.MatOfDouble(); val std = org.opencv.core.MatOfDouble()
            Core.meanStdDev(laplacian, mean, std)
            val blurVariance = std.toArray().firstOrNull()?.let { it * it } ?: 0.0
            val brightness = meanGray(gray)
            Imgproc.Canny(blurred, edges, 55.0, 150.0)
            Imgproc.findContours(edges, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
            val imageArea = width.toDouble() * height.toDouble()
            var bestArea = 0.0
            var bestRatio = 0.0
            var bestQuad: Array<Point>? = null
            for (contour in contours) {
                val curve = MatOfPoint2f(*contour.toArray())
                val perimeter = Imgproc.arcLength(curve, true)
                val approx = MatOfPoint2f()
                Imgproc.approxPolyDP(curve, approx, perimeter * 0.025, true)
                val points = approx.toArray()
                val polygon = MatOfPoint(*points)
                val area = Imgproc.contourArea(contour)
                if (points.size == 4 && Imgproc.isContourConvex(polygon) &&
                    area > imageArea * 0.12 && area > bestArea) {
                    val sides = points.indices.map { i ->
                        val a = points[i]; val b = points[(i + 1) % points.size]
                        hypot(a.x - b.x, a.y - b.y)
                    }.sorted()
                    val ratio = ((sides[0] + sides[1]) / 2.0) / ((sides[2] + sides[3]) / 2.0)
                    if (ratio in 0.58..0.86) {
                        bestArea = area; bestRatio = ratio; bestQuad = points
                    }
                }
                polygon.release(); curve.release(); approx.release()
            }
            val details = mutableListOf<String>()
            details += "Résolution : " + width + " × " + height + " px"
            details += when {
                blurVariance < 35.0 -> "Netteté faible : reprends la photo sans bouger."
                blurVariance < 100.0 -> "Netteté moyenne : les micro-défauts seront difficiles à voir."
                else -> "Netteté : niveau exploitable pour une analyse visuelle."
            }
            details += when {
                brightness < 45.0 -> "Photo trop sombre : augmente l’éclairage."
                brightness > 215.0 -> "Photo surexposée : réduis les reflets et l’exposition."
                else -> "Exposition globale : acceptable."
            }
            var centering: CenteringMeasurement? = null
            val quad = bestQuad
            if (quad != null) {
                details += "Contour quadrilatère compatible avec une carte détecté."
                details += "Rapport largeur/hauteur du contour : " + String.format(java.util.Locale.US, "%.3f", bestRatio)
                centering = measurePokemonBackCentering(rgba, quad)
                if (centering != null) {
                    details += "Centrage dos gauche/droite : " + centering.leftRightRatio
                    details += "Centrage dos haut/bas : " + centering.topBottomRatio
                    details += "Mesure après redressement de perspective, sur la transition bordure jaune / zone bleue."
                } else {
                    details += "Centrage non mesuré : motif jaune/bleu du dos Pokémon non reconnu avec assez de confiance."
                }
            } else details += "Aucun contour de carte suffisamment net détecté. Utilise un fond contrasté."
            val usable = blurVariance >= 35.0 && brightness in 45.0..215.0 && quad != null
            return PhotoAnalysis(if (usable) "Photo analysable" else "Photo à améliorer", details, width, height, centering)
        } finally {
            bitmap.recycle()
            rgba.release(); gray.release(); blurred.release(); laplacian.release()
            edges.release(); hierarchy.release()
            contours.forEach { it.release() }
        }
    }

    private fun meanGray(gray: Mat): Double {
        val mean = org.opencv.core.MatOfDouble()
        val std = org.opencv.core.MatOfDouble()
        Core.meanStdDev(gray, mean, std)
        val value = mean.toArray().firstOrNull() ?: 0.0
        mean.release(); std.release()
        return value
    }

    private fun measurePokemonBackCentering(source: Mat, corners: Array<Point>): CenteringMeasurement? {
        val ordered = orderCorners(corners)
        val w = 744.0; val h = 1039.0
        val src = MatOfPoint2f(*ordered)
        val dst = MatOfPoint2f(Point(0.0, 0.0), Point(w - 1, 0.0), Point(w - 1, h - 1), Point(0.0, h - 1))
        val transform = Imgproc.getPerspectiveTransform(src, dst)
        val warped = Mat(); val rgb = Mat(); val hsv = Mat(); val yellow = Mat()
        try {
            Imgproc.warpPerspective(source, warped, transform, Size(w, h))
            Imgproc.cvtColor(warped, rgb, Imgproc.COLOR_RGBA2RGB)
            Imgproc.cvtColor(rgb, hsv, Imgproc.COLOR_RGB2HSV)
            // Dos Pokémon standard : bordure jaune autour du champ bleu.
            Core.inRange(hsv, org.opencv.core.Scalar(12.0, 65.0, 65.0),
                org.opencv.core.Scalar(42.0, 255.0, 255.0), yellow)
            val top = medianYellowBand(yellow, true, true)
            val bottom = medianYellowBand(yellow, true, false)
            val left = medianYellowBand(yellow, false, true)
            val right = medianYellowBand(yellow, false, false)
            if (top == null || bottom == null || left == null || right == null) return null
            if (minOf(top, bottom, left, right) < 15 ||
                maxOf(top, bottom) > h * 0.28 || maxOf(left, right) > w * 0.28) return null
            val lr = left + right; val tb = top + bottom
            val lp = 100.0 * left / lr; val rp = 100.0 * right / lr
            val tp = 100.0 * top / tb; val bp = 100.0 * bottom / tb
            return CenteringMeasurement(lp, rp, tp, bp,
                String.format(java.util.Locale.US, "%.1f / %.1f %%", lp, rp),
                String.format(java.util.Locale.US, "%.1f / %.1f %%", tp, bp))
        } finally {
            src.release(); dst.release(); transform.release()
            warped.release(); rgb.release(); hsv.release(); yellow.release()
        }
    }

    private fun orderCorners(p: Array<Point>): Array<Point> {
        val tl = p.minBy { it.x + it.y }
        val br = p.maxBy { it.x + it.y }
        val tr = p.maxBy { it.x - it.y }
        val bl = p.minBy { it.x - it.y }
        return arrayOf(tl, tr, br, bl)
    }

    private fun medianYellowBand(mask: Mat, horizontal: Boolean, fromStart: Boolean): Int? {
        val extent = if (horizontal) mask.rows() else mask.cols()
        val crossExtent = if (horizontal) mask.cols() else mask.rows()
        val samples = ArrayList<Int>()
        var fraction = 0.30
        while (fraction <= 0.7001) {
            val cross = (crossExtent * fraction).toInt()
            var run = 0
            val limit = (extent * 0.30).toInt()
            for (offset in 0 until limit) {
                val along = if (fromStart) offset else extent - 1 - offset
                val pixel = if (horizontal) mask.get(along, cross) else mask.get(cross, along)
                if (pixel != null && pixel[0] > 0.0) run++ else {
                    if (run >= 10) samples += run
                    break
                }
            }
            fraction += 0.05
        }
        if (samples.size < 5) return null
        samples.sort()
        return samples[samples.size / 2]
    }
}