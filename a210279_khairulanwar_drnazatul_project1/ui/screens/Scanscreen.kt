package com.example.a210279_khairulanwar_drnazatul_project1.ui.screens

import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.a210279_khairulanwar_drnazatul_project1.AddProductResult
import com.example.a210279_khairulanwar_drnazatul_project1.R
import com.example.a210279_khairulanwar_drnazatul_project1.Screen
import com.example.a210279_khairulanwar_drnazatul_project1.ScanBuddyViewModel
import com.example.a210279_khairulanwar_drnazatul_project1.bitmapToBase64
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(viewModel: ScanBuddyViewModel, navController: NavHostController, initialBarcode: String? = null) {
    var selectedTab by remember { mutableIntStateOf(if (initialBarcode != null) 1 else 0) }
    val tabs = listOf("📷 Label Scan", "🔍 Barcode", "🔎 Search")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scan Product") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Image(painter = painterResource(id = R.drawable.bg), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))

            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor   = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                    contentColor     = Color.White
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected  = selectedTab == index,
                            onClick   = { selectedTab = index },
                            text      = {
                                Text(
                                    title,
                                    fontSize   = 11.sp,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                    maxLines   = 1
                                )
                            }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> ImageScanTab(viewModel, navController)
                    1 -> BarcodeScanTab(viewModel, navController, initialBarcode)
                    2 -> SearchTab(viewModel, navController)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageScanTab(viewModel: ScanBuddyViewModel, navController: NavHostController) {
    val context         = LocalContext.current
    val isLoading       by viewModel.isAiLoading.collectAsState()
    val imageScanResult by viewModel.imageScanResult.collectAsState()

    var productName      by remember { mutableStateOf("") }
    var category         by remember { mutableStateOf("") }
    var ingredients      by remember { mutableStateOf("") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var showError        by remember { mutableStateOf(false) }
    var imageReady       by remember { mutableStateOf(false) }
    val categories       = listOf("Food & Drinks", "Skin Care", "Body Care")

    LaunchedEffect(imageScanResult) {
        imageScanResult?.let { result ->
            if (result.success) {
                productName  = result.productName
                category     = result.category
                ingredients  = result.ingredients
                imageReady   = true
            }
            viewModel.clearImageScanResult()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        bitmap?.let {
            imageReady = false
            viewModel.analyzeIngredientImage(bitmapToBase64(it))
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            imageReady = false
            @Suppress("DEPRECATION")
            val bitmap = MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            viewModel.analyzeIngredientImage(bitmapToBase64(bitmap))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Scan Ingredient Label", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Point camera at the ingredient list on packaging", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { cameraLauncher.launch(null) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), enabled = !isLoading) {
                        Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Camera", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { galleryLauncher.launch("image/*") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), enabled = !isLoading) {
                        Icon(Icons.Default.Image, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery")
                    }
                }

                if (isLoading) {
                    Spacer(modifier = Modifier.height(12.dp))
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("🤖 Claude AI reading label...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }

                if (imageReady && !isLoading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)), shape = RoundedCornerShape(10.dp)) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("✅", fontSize = 16.sp); Spacer(modifier = Modifier.width(8.dp))
                            Text("Label read! Review & edit below.", color = Color(0xFF2E7D32), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Product Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (imageReady) {
                    Text("✅ Auto-filled by AI — edit if needed", style = MaterialTheme.typography.labelSmall, color = Color(0xFF2E7D32))
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(value = productName, onValueChange = { productName = it }, label = { Text("Product Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), isError = showError && productName.isBlank(), singleLine = true)
                Spacer(modifier = Modifier.height(12.dp))

                ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = it }) {
                    OutlinedTextField(value = category, onValueChange = {}, readOnly = true, label = { Text("Category") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) }, modifier = Modifier.fillMaxWidth().menuAnchor(), shape = RoundedCornerShape(12.dp), isError = showError && category.isBlank())
                    ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        categories.forEach { cat -> DropdownMenuItem(text = { Text(cat) }, onClick = { category = cat; categoryExpanded = false }) }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(value = ingredients, onValueChange = { ingredients = it }, label = { Text("Ingredients") }, placeholder = { Text("AI will fill this — or type manually") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), minLines = 4, isError = showError && ingredients.isBlank())

                if (showError) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("⚠️ Sila isi semua maklumat!", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (productName.isBlank() || category.isBlank() || ingredients.isBlank()) {
                            showError = true
                        } else {
                            viewModel.addProduct(name = productName, barcode = "N/A", category = category, ingredients = ingredients)
                            navController.navigate(Screen.ProductDetail.route)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(55.dp), shape = RoundedCornerShape(15.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyse Product", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeScanTab(viewModel: ScanBuddyViewModel, navController: NavHostController, initialBarcode: String? = null) {
    var productName      by remember { mutableStateOf("") }
    var barcode          by remember { mutableStateOf(initialBarcode ?: "") }
    var category         by remember { mutableStateOf("") }
    var ingredients      by remember { mutableStateOf("") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var showError        by remember { mutableStateOf(false) }
    var showDuplicate    by remember { mutableStateOf(false) }
    var notFound         by remember { mutableStateOf(false) }
    var aiAutoFilled     by remember { mutableStateOf(false) }
    val categories       = listOf("Food & Drinks", "Skin Care", "Body Care")

    val isBarcodeLoading by viewModel.isBarcodeLoading.collectAsState()
    val barcodeResult    by viewModel.barcodeLookupResult.collectAsState()

    LaunchedEffect(Unit) {
        if (barcode.isNotBlank()) {
            viewModel.lookupBarcode(barcode)
        }
    }

    LaunchedEffect(barcodeResult) {
        barcodeResult?.let { result ->
            if (result.success && result.found) {
                productName = result.productName
                category    = result.category
                ingredients = result.ingredients
                notFound    = false
                aiAutoFilled = true
            } else {
                notFound    = !result.found
                aiAutoFilled = false
            }
            viewModel.clearBarcodeLookup()
        }
    }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {
            barcode       = result.contents
            notFound      = false
            showDuplicate = false
            showError     = false
            aiAutoFilled  = false
            productName   = ""
            ingredients   = ""
            category      = ""
            viewModel.lookupBarcode(barcode)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.QrCodeScanner, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Scan Barcode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Point camera at product barcode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        scanLauncher.launch(ScanOptions().apply {
                            setPrompt("Scan product barcode")
                            setBeepEnabled(true)
                            setOrientationLocked(false)
                        })
                    },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Launch Camera Scanner", fontWeight = FontWeight.Bold)
                }

                if (isBarcodeLoading) {
                    Spacer(modifier = Modifier.height(12.dp))
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("🤖 AI identifying product...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                if (barcode.isNotBlank() && !isBarcodeLoading) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("✅ Barcode: $barcode", style = MaterialTheme.typography.bodySmall, color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                }
                if (notFound && !isBarcodeLoading) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("⚠️ Not identified — fill manually", style = MaterialTheme.typography.bodySmall, color = Color(0xFFF44336))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Product Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (aiAutoFilled) {
                    Text("✅ AI identified & auto-filled details", style = MaterialTheme.typography.labelSmall, color = Color(0xFF2E7D32))
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(value = productName, onValueChange = { productName = it; aiAutoFilled = false }, label = { Text("Product Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), isError = showError && productName.isBlank(), singleLine = true)
                Spacer(modifier = Modifier.height(12.dp))

                ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = it }) {
                    OutlinedTextField(value = category, onValueChange = {}, readOnly = true, label = { Text("Category") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) }, modifier = Modifier.fillMaxWidth().menuAnchor(), shape = RoundedCornerShape(12.dp), isError = showError && category.isBlank())
                    ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        categories.forEach { cat -> DropdownMenuItem(text = { Text(cat) }, onClick = { category = cat; categoryExpanded = false; aiAutoFilled = false }) }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(value = ingredients, onValueChange = { ingredients = it; aiAutoFilled = false }, label = { Text("Ingredients") }, placeholder = { Text("e.g. Aqua, Paraben, Vitamin E") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), minLines = 3, isError = showError && ingredients.isBlank())

                if (showError) { Spacer(modifier = Modifier.height(8.dp)); Text("⚠️ Sila isi semua maklumat!", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (showDuplicate) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)), shape = RoundedCornerShape(10.dp)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("⚠️", fontSize = 18.sp); Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Already scanned!", color = Color(0xFFE65100), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                Text("Showing existing data...", color = Color(0xFFE65100), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (productName.isBlank() || category.isBlank() || ingredients.isBlank()) {
                            showError = true; showDuplicate = false
                        } else {
                            when (viewModel.addProduct(name = productName, barcode = barcode.ifBlank { "N/A" }, category = category, ingredients = ingredients)) {
                                is AddProductResult.Success       -> { productName = ""; barcode = ""; category = ""; ingredients = ""; notFound = false; navController.navigate(Screen.ProductDetail.route) }
                                is AddProductResult.AlreadyExists -> { showDuplicate = true; showError = false; navController.navigate(Screen.ProductDetail.route) }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(55.dp), shape = RoundedCornerShape(15.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, null); Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyse Product", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { navController.navigate(Screen.ProductList.route) }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(15.dp)) {
                    Text("View All Products →", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun SearchTab(viewModel: ScanBuddyViewModel, navController: NavHostController) {
    var query           by remember { mutableStateOf("") }
    val isSearchLoading by viewModel.isSearchLoading.collectAsState()
    val searchResult    by viewModel.productSearchResult.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("🔎 Search Product", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Cari produk tanpa perlu scan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = query, onValueChange = { query = it; viewModel.clearSearchResult() },
                    label       = { Text("Product name") },
                    placeholder = { Text("e.g. Cetaphil, Milo, Nivea") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (query.isNotBlank()) IconButton(onClick = { query = ""; viewModel.clearSearchResult() }) { Icon(Icons.Default.Close, null) }
                    },
                    modifier    = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick  = { if (query.isNotBlank()) viewModel.searchProduct(query) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape    = RoundedCornerShape(12.dp),
                    enabled  = query.isNotBlank() && !isSearchLoading
                ) {
                    if (isSearchLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Searching...")
                    } else {
                        Icon(Icons.Default.Search, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Search & Analyse", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        searchResult?.let { result ->
            Spacer(modifier = Modifier.height(16.dp))
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                colors   = CardDefaults.elevatedCardColors(containerColor = if (result.found) Color(0xFFE8F5E9) else Color(0xFFFFF3E0))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        if (result.found) "✅ Product Found" else "⚠️ Not in database — review ingredients",
                        fontWeight = FontWeight.Bold,
                        color      = if (result.found) Color(0xFF2E7D32) else Color(0xFFE65100),
                        style      = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("📦 ${result.productName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("🗂️ ${result.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    if (result.ingredients.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(result.ingredients, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            viewModel.addProduct(name = result.productName, barcode = "N/A", category = result.category, ingredients = result.ingredients.ifBlank { "Unknown" })
                            navController.navigate(Screen.ProductDetail.route)
                        },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Analyse This Product →", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}