package com.example.a210279_khairulanwar_drnazatul_project1

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScanBuddyViewModel : ViewModel() {

    // ── API key ───────────────────────────────────────────────────────────────
    private val apiKey       = BuildConfig.CLAUDE_API_KEY
    private val claudeModel  = "claude-3-5-sonnet-20240620"

    // ── State flows ───────────────────────────────────────────────────────────
    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _selectedProduct = MutableStateFlow<Product?>(null)
    val selectedProduct: StateFlow<Product?> = _selectedProduct.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private val _isBarcodeLoading = MutableStateFlow(false)
    val isBarcodeLoading: StateFlow<Boolean> = _isBarcodeLoading.asStateFlow()

    private val _isSearchLoading = MutableStateFlow(false)
    val isSearchLoading: StateFlow<Boolean> = _isSearchLoading.asStateFlow()

    private val _imageScanResult = MutableStateFlow<ScanResult?>(null)
    val imageScanResult: StateFlow<ScanResult?> = _imageScanResult.asStateFlow()

    private val _barcodeLookupResult = MutableStateFlow<ScanResult?>(null)
    val barcodeLookupResult: StateFlow<ScanResult?> = _barcodeLookupResult.asStateFlow()

    private val _productSearchResult = MutableStateFlow<ScanResult?>(null)
    val productSearchResult: StateFlow<ScanResult?> = _productSearchResult.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    // ─────────────────────────────────────────────────────────────────────────
    //  Profile
    // ─────────────────────────────────────────────────────────────────────────
    fun saveProfile(profile: UserProfile) {
        _userProfile.value = profile
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Products & Delete
    // ─────────────────────────────────────────────────────────────────────────
    fun selectProduct(product: Product) {
        _selectedProduct.value = product
        _chatMessages.value    = emptyList()
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            _products.value = _products.value.filter { it.id != product.id }
            if (_selectedProduct.value?.id == product.id) {
                _selectedProduct.value = null
            }
        }
    }

    fun addProduct(
        name        : String,
        barcode     : String,
        category    : String,
        ingredients : String
    ): AddProductResult {
        if (barcode != "N/A" && _products.value.any { it.barcode == barcode }) {
            val existing = _products.value.first { it.barcode == barcode }
            _selectedProduct.value = existing
            return AddProductResult.AlreadyExists
        }

        if (_products.value.any { it.name.trim().lowercase() == name.trim().lowercase() }) {
            val existing = _products.value.first { it.name.trim().lowercase() == name.trim().lowercase() }
            _selectedProduct.value = existing
            return AddProductResult.AlreadyExists
        }

        val profile = _userProfile.value
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())

        val bannedList = profile.bannedIngredients.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val foundBanned = bannedList.filter { ingredients.lowercase().contains(it) }.map { it.replaceFirstChar { c -> c.uppercase() } }

        val allergenList = profile.allergens.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val foundAllergens = allergenList.filter { ingredients.lowercase().contains(it) }.map { it.replaceFirstChar { c -> c.uppercase() } }

        val baseScore = when {
            foundBanned.isNotEmpty()    -> (10..30).random()
            foundAllergens.isNotEmpty() -> (25..45).random()
            else                        -> (60..85).random()
        }
        val isSafe = foundBanned.isEmpty() && foundAllergens.isEmpty()

        val product = Product(
            name              = name,
            barcode           = barcode,
            category          = category,
            ingredients       = ingredients,
            healthScore       = baseScore,
            isSafe            = isSafe,
            scoreLabel        = if (baseScore >= 80) "Sangat Sesuai" else if (baseScore >= 60) "Sesuai" else "Berhati-hati",
            safetyNote        = if (isSafe) "Sedang menganalisis produk..." else "Mengandungi bahan yang perlu dielak",
            dateScanned       = dateStr,
            foundBannedList   = foundBanned,
            foundAllergenList = foundAllergens
        )

        _products.value        = listOf(product) + _products.value
        _selectedProduct.value = product
        analyseProduct(product)
        return AddProductResult.Success
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Clear Results (Penyelesaian Ralat Red Line)
    // ─────────────────────────────────────────────────────────────────────────
    fun clearSearchResult() { _productSearchResult.value = null }
    fun clearBarcodeLookup() { _barcodeLookupResult.value = null }
    fun clearImageScanResult() { _imageScanResult.value = null }
    fun clearChat() { _chatMessages.value = emptyList() }

    // ─────────────────────────────────────────────────────────────────────────
    //  Chat Logic
    // ─────────────────────────────────────────────────────────────────────────
    fun sendChatMessage(text: String, product: Product) {
        viewModelScope.launch {
            val userMsg = ChatMessage("user", text)
            _chatMessages.value = _chatMessages.value + userMsg
            _isAiLoading.value = true

            try {
                val prompt = """
                    User asks: "$text"
                    About product: ${product.name}
                    Ingredients: ${product.ingredients}
                    
                    User Profile:
                    Skin: ${_userProfile.value.skinType}, ${_userProfile.value.skinCondition}
                    Hair: ${_userProfile.value.hairCondition}
                    Body: ${_userProfile.value.bodyCondition}
                    Allergens: ${_userProfile.value.allergens}
                    Diet: ${_userProfile.value.dietType}
                    Banned: ${_userProfile.value.bannedIngredients}

                    Answer concisely as a health expert in Malay (Bahasa Melayu).
                """.trimIndent()

                val rawResponse = callClaude(prompt)
                val aiMsg = ChatMessage("assistant", rawResponse.ifBlank { "Maaf, saya tidak dapat memproses permintaan anda." })
                _chatMessages.value = _chatMessages.value + aiMsg
            } catch (e: Exception) {
                _chatMessages.value = _chatMessages.value + ChatMessage("assistant", "Ralat: ${e.message}")
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  AI & Search Logic
    // ─────────────────────────────────────────────────────────────────────────
    private fun analyseProduct(product: Product) {
        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                val prompt  = buildAnalysisPrompt(product, _userProfile.value)
                val raw     = callClaude(prompt)
                val updated = parseAnalysisResponse(raw, product)
                _products.value = _products.value.map { if (it.id == product.id) updated else it }
                _selectedProduct.value = updated
            } catch (e: Exception) { e.printStackTrace() } finally { _isAiLoading.value = false }
        }
    }

    fun searchProduct(query: String) {
        viewModelScope.launch {
            _isSearchLoading.value = true
            try {
                val prompt = "Search details for product: $query. Return JSON {found:bool, productName:str, category:str, ingredients:str}"
                val raw = callClaude(prompt)
                val json = JSONObject(raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim())
                _productSearchResult.value = ScanResult(
                    success = true,
                    found = json.optBoolean("found"),
                    productName = json.optString("productName"),
                    category = json.optString("category"),
                    ingredients = json.optString("ingredients")
                )
            } catch (e: Exception) { _productSearchResult.value = ScanResult(success = false) } finally { _isSearchLoading.value = false }
        }
    }

    fun analyzeIngredientImage(base64Image: String) {
        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                val prompt = "Identify the product name, category (Food & Drinks, Skin Care, or Body Care), and the full list of ingredients from this image. Return JSON {success:bool, found:bool, productName:str, category:str, ingredients:str}"
                val raw = callClaudeWithImage(prompt, base64Image)
                val json = JSONObject(raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim())
                _imageScanResult.value = ScanResult(
                    success = true,
                    found = json.optBoolean("found", true),
                    productName = json.optString("productName"),
                    category = json.optString("category"),
                    ingredients = json.optString("ingredients")
                )
            } catch (e: Exception) {
                _imageScanResult.value = ScanResult(success = false)
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    fun lookupBarcode(barcode: String) {
        viewModelScope.launch {
            _isBarcodeLoading.value = true
            try {
                val prompt = "Identify this product by barcode: $barcode. Provide product name, category (Food & Drinks, Skin Care, or Body Care), and ingredients list. Return JSON {success:bool, found:bool, productName:str, category:str, ingredients:str}"
                val raw = callClaude(prompt)
                val json = JSONObject(raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim())
                _barcodeLookupResult.value = ScanResult(
                    success = true,
                    found = json.optBoolean("found", true),
                    productName = json.optString("productName"),
                    category = json.optString("category"),
                    ingredients = json.optString("ingredients")
                )
            } catch (e: Exception) {
                _barcodeLookupResult.value = ScanResult(success = false)
            } finally {
                _isBarcodeLoading.value = false
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Missing functions (Claude API)
    // ─────────────────────────────────────────────────────────────────────────

    private fun buildAnalysisPrompt(product: Product, profile: UserProfile): String {
        return """
            Bertindak sebagai pakar pemakanan dan kesihatan. Analisis produk berikut berdasarkan profil pengguna.
            
            PRODUK:
            Nama: ${product.name}
            Kategori: ${product.category}
            Bahan-bahan: ${product.ingredients}
            
            PROFIL PENGGUNA:
            Jenis Kulit: ${profile.skinType}
            Keadaan Kulit: ${profile.skinCondition}
            Keadaan Rambut: ${profile.hairCondition}
            Keadaan Badan: ${profile.bodyCondition}
            Alergi: ${profile.allergens}
            Jenis Diet: ${profile.dietType}
            Bahan Dilarang: ${profile.bannedIngredients}
            
            Sila berikan analisis dalam format JSON sahaja seperti berikut:
            {
              "healthScore": 0-100,
              "isSafe": true/false,
              "scoreLabel": "Sangat Sesuai/Sesuai/Berhati-hati/Tidak Sesuai",
              "safetyNote": "Ringkasan ringkas keselamatan",
              "foundBannedList": ["bahan dilarang yang dijumpai"],
              "foundAllergenList": ["alergen yang dijumpai"],
              "ingredientDetails": [
                { "name": "nama bahan", "riskLevel": "SAFE/LOW/MODERATE/HIGH", "description": "penerangan ringkas" }
              ],
              "alternatives": ["nama produk alternatif yang lebih selamat"],
              "aiSummary": "Rumusan AI yang lebih panjang tentang produk ini untuk pengguna",
              "alerts": ["Amaran khusus jika ada"]
            }
        """.trimIndent()
    }

    private suspend fun callClaude(prompt: String): String = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://api.anthropic.com/v1/messages")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-api-key", apiKey)
            conn.setRequestProperty("anthropic-version", "2023-06-01")
            conn.doOutput = true

            val jsonBody = JSONObject().apply {
                put("model", claudeModel)
                put("max_tokens", 2048)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    })
                })
            }

            conn.outputStream.use { it.write(jsonBody.toString().toByteArray()) }

            if (conn.responseCode == 200) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(response)
                val contentArray = jsonResponse.getJSONArray("content")
                if (contentArray.length() > 0) {
                    return@withContext contentArray.getJSONObject(0).getString("text")
                }
            } else {
                val error = conn.errorStream?.bufferedReader()?.use { it.readText() }
                println("Claude API Error: ${conn.responseCode} - $error")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        ""
    }

    private fun parseAnalysisResponse(response: String, product: Product): Product {
        return try {
            val jsonStr = response.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val json = JSONObject(jsonStr)
            
            val ingredientDetails = mutableListOf<IngredientDetail>()
            val detailsArray = json.optJSONArray("ingredientDetails")
            if (detailsArray != null) {
                for (i in 0 until detailsArray.length()) {
                    val item = detailsArray.getJSONObject(i)
                    ingredientDetails.add(IngredientDetail(
                        name = item.optString("name"),
                        riskLevel = try { RiskLevel.valueOf(item.optString("riskLevel", "SAFE")) } catch(e:Exception) { RiskLevel.SAFE },
                        description = item.optString("description")
                    ))
                }
            }

            product.copy(
                healthScore = json.optInt("healthScore", product.healthScore),
                isSafe = json.optBoolean("isSafe", product.isSafe),
                scoreLabel = json.optString("scoreLabel", product.scoreLabel),
                safetyNote = json.optString("safetyNote", product.safetyNote),
                foundBannedList = json.optJSONArray("foundBannedList")?.let { arr -> List(arr.length()) { arr.getString(it) } } ?: product.foundBannedList,
                foundAllergenList = json.optJSONArray("foundAllergenList")?.let { arr -> List(arr.length()) { arr.getString(it) } } ?: product.foundAllergenList,
                ingredientDetails = ingredientDetails,
                alternatives = json.optJSONArray("alternatives")?.let { arr -> List(arr.length()) { arr.getString(it) } } ?: product.alternatives,
                aiSummary = json.optString("aiSummary", product.aiSummary),
                alerts = json.optJSONArray("alerts")?.let { arr -> List(arr.length()) { arr.getString(it) } } ?: product.alerts
            )
        } catch (e: Exception) {
            e.printStackTrace()
            product
        }
    }

    suspend fun callClaudeWithImage(prompt: String, base64Image: String): String = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://api.anthropic.com/v1/messages")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-api-key", apiKey)
            conn.setRequestProperty("anthropic-version", "2023-06-01")
            conn.doOutput = true

            val contentArray = JSONArray().apply {
                put(JSONObject().apply {
                    put("type", "image")
                    put("source", JSONObject().apply {
                        put("type", "base64")
                        put("media_type", "image/jpeg")
                        put("data", base64Image)
                    })
                })
                put(JSONObject().apply {
                    put("type", "text")
                    put("text", prompt)
                })
            }

            val jsonBody = JSONObject().apply {
                put("model", claudeModel)
                put("max_tokens", 2048)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", contentArray)
                    })
                })
            }

            conn.outputStream.use { it.write(jsonBody.toString().toByteArray()) }

            if (conn.responseCode == 200) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(response)
                val content = jsonResponse.getJSONArray("content")
                if (content.length() > 0) {
                    return@withContext content.getJSONObject(0).getString("text")
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        ""
    }
}