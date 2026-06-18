package com.example.a210279_khairulanwar_drnazatul_project1.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.a210279_khairulanwar_drnazatul_project1.Screen
import com.example.a210279_khairulanwar_drnazatul_project1.ScanBuddyViewModel
import com.example.a210279_khairulanwar_drnazatul_project1.ui.components.*
import com.example.a210279_khairulanwar_drnazatul_project1.R
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@Composable
fun HomeScreen(viewModel: ScanBuddyViewModel, navController: NavHostController) {
    val profile by viewModel.userProfile.collectAsState()
    val products by viewModel.products.collectAsState()
    val safeCount = products.count { it.isSafe }
    val unsafeCount = products.count { !it.isSafe }
    val avgScore = if (products.isEmpty()) 0 else products.sumOf { it.healthScore } / products.size

    val scanLauncher = androidx.activity.compose.rememberLauncherForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {
            navController.navigate(Screen.Scan.createRoute(result.contents))
        }
    }

    // Shadow helper supaya tulisan lebih terserlah
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.6f),
        offset = Offset(2f, 2f),
        blurRadius = 4f
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // ── Background Image ──
        Image(
            painter = painterResource(id = R.drawable.background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Overlay gelap nipis supaya background tidak terlalu "terang" mengganggu tulisan
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f)))

        Surface(
            color = Color.Transparent,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState())) {

                // ── Header ──
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(50.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) { Text("🐱", fontSize = 26.sp) }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "ScanBuddy",
                        style = MaterialTheme.typography.headlineMedium.copy(shadow = textShadow),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    "Welcome back,",
                    style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
                    color = Color.White.copy(alpha = 0.9f)
                )
                Text(
                    profile.name.ifBlank { "User" },
                    style = MaterialTheme.typography.headlineLarge.copy(shadow = textShadow),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    "Scan smarter. Live better.",
                    style = MaterialTheme.typography.bodySmall.copy(shadow = textShadow),
                    color = Color.White.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Responsible Consumption",
                    style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
                    color = Color.White.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // ── Scan Banner ──
                Box(
                    modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(30.dp))
                        .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer.copy(0.9f), MaterialTheme.colorScheme.primary.copy(0.9f)))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Scan Barcode", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val options = ScanOptions().apply {
                                    setPrompt("Scan a product barcode")
                                    setBeepEnabled(true)
                                    setOrientationLocked(false)
                                    captureActivity = null
                                }
                                scanLauncher.launch(options)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Scanner", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ── Stats ──
                Text("My Stats", style = MaterialTheme.typography.titleMedium.copy(shadow = textShadow), color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(modifier = Modifier.weight(1f), emoji = "✅", value = "$safeCount",   label = "Safe",      color = Color(0xFF4CAF50))
                    StatCard(modifier = Modifier.weight(1f), emoji = "⚠️", value = "$unsafeCount", label = "Unsafe",    color = Color(0xFFF44336))
                    StatCard(modifier = Modifier.weight(1f), emoji = "📊", value = "$avgScore",    label = "Avg Score", color = Color(0xFFFFD600))
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ── Profile ──
                Text("My Profile", style = MaterialTheme.typography.titleMedium.copy(shadow = textShadow), color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))

                // Kad maklumat (Warna background kad ini dikekalkan supaya tulisan di dalamnya jelas)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileInfoCard(emoji = "💧", title = "Skin Type", value = profile.skinType.ifBlank { "Not set" }, modifier = Modifier.weight(1f), onClick = { navController.navigate(Screen.EditProfile.createRoute("skin_type")) })
                    ProfileInfoCard(emoji = "🥗", title = "Diet",      value = profile.dietType.ifBlank { "None" },    modifier = Modifier.weight(1f), onClick = { navController.navigate(Screen.EditProfile.createRoute("diet_type")) })
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileInfoCard(emoji = "✨", title = "Skin Cond.", value = profile.skinCondition.ifBlank { "Not set" }, modifier = Modifier.weight(1f), onClick = { navController.navigate(Screen.EditProfile.createRoute("skin_condition")) })
                    ProfileInfoCard(emoji = "💇", title = "Hair Cond.", value = profile.hairCondition.ifBlank { "Not set" }, modifier = Modifier.weight(1f), onClick = { navController.navigate(Screen.EditProfile.createRoute("hair_condition")) })
                }

                Spacer(modifier = Modifier.height(12.dp))

                IngredientCard(emoji = "✅", title = "Safe Ingredients",   value = profile.safeIngredients.ifBlank   { "None set" }, valueColor = Color(0xFF2E7D32), titleColor = Color(0xFF2E7D32), onClick = { navController.navigate(Screen.EditProfile.createRoute("safe_ingredients")) })
                Spacer(modifier = Modifier.height(10.dp))
                IngredientCard(emoji = "🚫", title = "Banned Ingredients", value = profile.bannedIngredients.ifBlank { "None set" }, valueColor = Color(0xFFC62828), titleColor = Color(0xFFC62828), onClick = { navController.navigate(Screen.EditProfile.createRoute("banned_ingredients")) })
                Spacer(modifier = Modifier.height(10.dp))
                IngredientCard(emoji = "⚠️", title = "My Allergens",       value = profile.allergens.ifBlank         { "None set" }, valueColor = Color(0xFFE65100), titleColor = Color(0xFFE65100), onClick = { navController.navigate(Screen.EditProfile.createRoute("allergens")) })

                Spacer(modifier = Modifier.height(24.dp))

                // ── Recent Scans ──
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent Scans", style = MaterialTheme.typography.titleMedium.copy(shadow = textShadow), color = Color.White)
                    TextButton(onClick = { navController.navigate(Screen.ProductList.route) }) {
                        Text("See All →", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (products.isEmpty()) {
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No scans yet. Tap 'Open Scanner' to start!", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    products.take(3).forEach { product ->
                        RecentScanCard(product = product, onClick = {
                            viewModel.selectProduct(product)
                            navController.navigate(Screen.ProductDetail.route)
                        })
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}