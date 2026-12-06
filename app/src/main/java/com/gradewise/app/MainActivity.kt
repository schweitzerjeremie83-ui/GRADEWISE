package com.gradewise.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.gradewise.app.vision.CardPhotoAnalyzer
import com.gradewise.app.vision.PhotoAnalysis

private val Ink = Color(0xFF10131B)
private val Panel = Color(0xFF1B2130)
private val Accent = Color(0xFFB7F36B)
private val Muted = Color(0xFF9BA5B5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GradewiseTheme { GradewiseHome() } }
    }
}

@Composable
private fun GradewiseTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Accent,
        onPrimary = Ink, onBackground = Color.White, onSurface = Color.White
    ), content = content)
}

@Composable
private fun GradewiseHome() {
    var selected by remember { mutableStateOf("Scanner") }
    Scaffold(
        containerColor = Ink,
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                listOf("Scanner", "Collection", "Marché", "Profil").forEach { item ->
                    val icon = when(item) {
                        "Scanner" -> Icons.Rounded.DocumentScanner
                        "Collection" -> Icons.Rounded.Collections
                        "Marché" -> Icons.Rounded.ShowChart
                        else -> Icons.Rounded.Person
                    }
                    NavigationBarItem(
                        selected = selected == item,
                        onClick = { selected = item },
                        icon = { Icon(icon, contentDescription = item) },
                        label = { Text(item) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent,
                            indicatorColor = Color(0xFF303A27),
                            selectedTextColor = Accent
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState()).padding(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("GRADEWISE", color = Accent, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Raw in. Grade out.", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Surface(color = Panel, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.AccountCircle, null,
                        modifier = Modifier.padding(12.dp), tint = Muted)
                }
            }
            Spacer(Modifier.height(28.dp))
            when(selected) {
                "Scanner" -> ScannerContent()
                "Collection" -> EmptySection(
                    "Ta collection",
                    "Tes analyses et tes cartes gradées apparaîtront ici.",
                    Icons.Rounded.Collections
                )
                "Marché" -> EmptySection(
                    "Analyse de rentabilité",
                    "Compare les valeurs raw, PSA 9 et PSA 10 pour calculer ton prix d'achat maximal.",
                    Icons.Rounded.ShowChart
                )
                else -> EmptySection(
                    "Réglages",
                    "Configure les préférences d'analyse et les coûts de gradation.",
                    Icons.Rounded.Settings
                )
            }
        }
    }
}

@Composable
private fun ScannerContent() {
    var selectedPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var analyses by remember { mutableStateOf<List<PhotoAnalysis>>(emptyList()) }
    var analyzing by remember { mutableStateOf(false) }
    var analysisError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        selectedPhotos = uris.take(6)
        analyses = emptyList()
        analysisError = null
    }

    Text("PRÉ-GRADATION", color = Muted, fontSize = 11.sp,
        fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(10.dp))
    Text("Évalue ta prochaine trouvaille.", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(18.dp))
    Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            if (selectedPhotos.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(190.dp).background(Color(0xFF252D3D), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, tint = Accent, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Importe les photos de ta carte", fontWeight = FontWeight.SemiBold)
                        Text("Recto, verso et détails rapprochés", color = Muted, fontSize = 12.sp)
                    }
                }
            } else {
                Text("${selectedPhotos.size} photo(s) sélectionnée(s)", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    selectedPhotos.forEachIndexed { index, uri ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AsyncImage(model = uri, contentDescription = "Photo ${index + 1} de la carte", modifier = Modifier.size(width = 116.dp, height = 154.dp))
                            Spacer(Modifier.height(5.dp))
                            Text("Photo ${index + 1}", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, null); Spacer(Modifier.width(8.dp))
                Text(if (selectedPhotos.isEmpty()) "Sélectionner des photos" else "Modifier les photos", fontWeight = FontWeight.Bold)
            }
            if (selectedPhotos.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        analyzing = true
                        analyses = emptyList()
                        analysisError = null
                        scope.launch {
                            try {
                                analyses = withContext(Dispatchers.IO) {
                                    selectedPhotos.map { CardPhotoAnalyzer.analyze(context, it) }
                                }
                            } catch (e: Exception) {
                                analysisError = e.localizedMessage ?: "Erreur pendant l'analyse"
                            } finally {
                                analyzing = false
                            }
                        }
                    },
                    enabled = !analyzing,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303A27), contentColor = Accent),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (analyzing) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Accent)
                    else Icon(Icons.Rounded.DocumentScanner, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (analyzing) "Analyse des photos…" else "Lancer l'analyse", fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { selectedPhotos = emptyList(); analyses = emptyList(); analysisError = null }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.Rounded.DeleteOutline, null); Spacer(Modifier.width(6.dp))
                    Text("Effacer la sélection", color = Muted)
                }
            }
            analysisError?.let {
                Text("Échec de l'analyse : $it", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
            analyses.forEachIndexed { index, result ->
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFF394253))
                Spacer(Modifier.height(10.dp))
                Text("PHOTO ${index + 1} — ${result.title}", color = Accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                result.details.forEach { detail ->
                    Text("• $detail", color = Color(0xFFD4D9E2), fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Analyse locale : netteté, exposition et détection du contour externe. Aucun grade PSA n'est encore calculé.", color = Muted, fontSize = 11.sp)
        }
    }
    Spacer(Modifier.height(24.dp))
    Text("MOTEURS D'ANALYSE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(10.dp))
    FeatureRow(Icons.Rounded.CenterFocusStrong, "Détection de carte", "Contour externe et proportions géométriques")
    FeatureRow(Icons.Rounded.Search, "Qualité photo", "Netteté et exposition mesurées")
    FeatureRow(Icons.Rounded.AutoGraph, "Grade predictor", "Non activé : calibration nécessaire")
    FeatureRow(Icons.Rounded.Calculate, "Profit analyzer", "Calculateur de rentabilité à connecter à une inspection")
    Spacer(Modifier.height(18.dp))
    Surface(color = Color(0xFF29251C), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Info, null, tint = Accent); Spacer(Modifier.width(10.dp))
            Text("Cette première analyse ne mesure pas encore le centrage des bordures imprimées ni les micro-défauts. Elle ne fournit aucune note PSA.", color = Color(0xFFE7DDBF), fontSize = 12.sp)
        }
    }
}

@Composable
private fun FeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Surface(color = Panel, shape = RoundedCornerShape(12.dp)) {
            Icon(icon, null, tint = Accent, modifier = Modifier.padding(12.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun EmptySection(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(color = Panel, shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(38.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = Muted)
        }
    }
}
