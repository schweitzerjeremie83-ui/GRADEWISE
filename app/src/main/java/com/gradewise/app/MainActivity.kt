package com.gradewise.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, indicatorColor = Color(0xFF303A27), selectedTextColor = Accent)
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("GRADEWISE", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Raw in. Grade out.", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Surface(color = Panel, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.AccountCircle, null, modifier = Modifier.padding(12.dp), tint = Muted)
                }
            }
            Spacer(Modifier.height(28.dp))
            when(selected) {
                "Scanner" -> ScannerContent()
                "Collection" -> EmptySection("Ta collection", "Tes analyses et tes cartes gradées apparaîtront ici.", Icons.Rounded.Collections)
                "Marché" -> EmptySection("Analyse de rentabilité", "Compare les valeurs raw, PSA 9 et PSA 10 pour calculer ton prix d'achat maximal.", Icons.Rounded.ShowChart)
                else -> EmptySection("Réglages", "Configure les préférences d'analyse et les coûts de gradation.", Icons.Rounded.Settings)
            }
        }
    }
}

@Composable
private fun ScannerContent() {
    Text("PRÉ-GRADATION", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(10.dp))
    Text("Évalue ta prochaine trouvaille.", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(18.dp))
    Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Box(Modifier.fillMaxWidth().height(190.dp).background(Color(0xFF252D3D), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, tint = Accent, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Importer les photos de ta carte", fontWeight = FontWeight.SemiBold)
                    Text("Recto, verso et détails rapprochés", color = Muted, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = { /* Photo picker integration is next implementation step */ }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Rounded.PhotoLibrary, null)
                Spacer(Modifier.width(8.dp))
                Text("Sélectionner des photos", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text("Analyse photo en préparation — aucune note n'est générée sans images exploitables.", color = Muted, fontSize = 11.sp)
        }
    }
    Spacer(Modifier.height(24.dp))
    Text("MOTEURS D'ANALYSE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    Spacer(Modifier.height(10.dp))
    FeatureRow(Icons.Rounded.CenterFocusStrong, "Centrage", "Mesure géométrique des bordures")
    FeatureRow(Icons.Rounded.Search, "Surface & état", "Rayures, plis, whitening et défauts")
    FeatureRow(Icons.Rounded.AutoGraph, "Grade predictor", "Estimation probabiliste PSA 1–10")
    FeatureRow(Icons.Rounded.Calculate, "Profit analyzer", "Marge nette et risque par scénario")
    Spacer(Modifier.height(18.dp))
    Surface(color = Color(0xFF29251C), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Info, null, tint = Accent)
            Spacer(Modifier.width(10.dp))
            Text("GRADEWISE fournit une pré-évaluation indicative. Seul PSA attribue la note officielle ; une photo ne révèle pas tous les défauts.", color = Color(0xFFE7DDBF), fontSize = 12.sp)
        }
    }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = Panel, shape = RoundedCornerShape(12.dp)) { Icon(icon, null, tint = Accent, modifier = Modifier.padding(12.dp)) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun EmptySection(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(38.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = Muted)
        }
    }
}
