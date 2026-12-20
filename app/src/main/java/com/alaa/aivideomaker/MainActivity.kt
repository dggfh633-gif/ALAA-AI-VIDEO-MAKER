package com.alaa.aivideomaker

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val SUPABASE_URL = "https://tidworlcgnqsvvfduiws.supabase.co"
private const val SUPABASE_KEY = "sb_publishable_pbQhIADol08DdXU2-N7JGg_PNAdUibP"
private val Blue = Color(0xFF1976D2)
private val Navy = Color(0xFF0A2855)
private val Pale = Color(0xFF4FC3F7)

private object LocalEngine {
    val loadStatus: String = try {
        System.loadLibrary("stable-diffusion")
        "مكتبة محرك الذكاء الاصطناعي موجودة وتم تحميلها على الجهاز."
    } catch (e: UnsatisfiedLinkError) {
        "تعذر تحميل مكتبة المحرك: " + (e.message ?: "مكتبة غير متوافقة")
    } catch (e: Exception) {
        "المحرك غير متاح حالياً: " + (e.message ?: "خطأ غير معروف")
    }
}

private object Cloud {
    private fun request(path: String, method: String, body: JSONObject? = null, token: String? = null, prefer: String? = null): String {
        val conn = (URL("$SUPABASE_URL$path").openConnection() as HttpURLConnection)
        conn.requestMethod = method
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.setRequestProperty("apikey", SUPABASE_KEY)
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Authorization", "Bearer ${token ?: SUPABASE_KEY}")
        if (prefer != null) conn.setRequestProperty("Prefer", prefer)
        if (body != null) {
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val result = stream?.bufferedReader()?.use { it.readText() } ?: ""
        conn.disconnect()
        if (code !in 200..299) {
            val message = try { JSONObject(result).optString("msg", JSONObject(result).optString("message", result)) } catch (_: Exception) { result }
            throw Exception("HTTP $code: $message")
        }
        return result
    }

    fun signIn(email: String, password: String): JSONObject =
        JSONObject(request("/auth/v1/token?grant_type=password", "POST",
            JSONObject().put("email", email).put("password", password)))

    fun signUp(email: String, password: String): JSONObject =
        JSONObject(request("/auth/v1/signup", "POST",
            JSONObject().put("email", email).put("password", password)))

    fun saveCharacter(token: String, userId: String, name: String, look: String, clothes: String, voice: String) {
        val row = JSONObject().put("user_id", userId).put("name", name)
            .put("look", look).put("clothes", clothes).put("voice", voice)
        request("/rest/v1/user_characters", "POST", row, token, "return=minimal")
    }

    fun loadCharacters(token: String, userId: String): JSONArray =
        JSONArray(request("/rest/v1/user_characters?select=id,name,look,clothes,voice,updated_at&user_id=eq.$userId&order=updated_at.desc", "GET", token = token))

    fun saveProject(token: String, userId: String, prompt: String, type: String, ratio: String) {
        val row = JSONObject().put("user_id", userId).put("title", "مشروع جديد")
            .put("prompt", prompt).put("project_type", type).put("aspect_ratio", ratio)
        request("/rest/v1/video_projects", "POST", row, token, "return=minimal")
    }

    fun loadProjects(token: String, userId: String): JSONArray =
        JSONArray(request("/rest/v1/video_projects?select=id,title,prompt,project_type,aspect_ratio,updated_at&user_id=eq.$userId&order=updated_at.desc", "GET", token = token))
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudioScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("alaa_studio", Context.MODE_PRIVATE) }
    var token by remember { mutableStateOf(prefs.getString("access_token", null)) }
    var userId by remember { mutableStateOf(prefs.getString("user_id", null)) }
    var email by remember { mutableStateOf(prefs.getString("email", "") ?: "") }
    var page by remember { mutableStateOf(if (token == null) "account" else "home") }
    var register by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("موشن جرافيك 2D") }
    var ratio by remember { mutableStateOf("9:16") }
    var characterName by remember { mutableStateOf("") }
    var characterLook by remember { mutableStateOf("") }
    var characterClothes by remember { mutableStateOf("") }
    var characterVoice by remember { mutableStateOf("") }
    var cloudInfo by remember { mutableStateOf("بياناتك السحابية خاصة بحسابك.") }
    var cloudList by remember { mutableStateOf("") }
    val formats = listOf("موشن جرافيك 2D", "إعلان", "قصة قصيرة")
    val ratios = listOf("9:16", "16:9", "1:1")

    fun backgroundWork(action: () -> String) {
        if (busy) return
        busy = true
        Thread {
            val result = try { action() } catch (e: Exception) { "ERROR: ${e.message ?: "تعذر الاتصال"}" }
            (context as Activity).runOnUiThread {
                busy = false
                if (result.startsWith("ERROR:")) Toast.makeText(context, result.removePrefix("ERROR:"), Toast.LENGTH_LONG).show()
                else Toast.makeText(context, result, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    Scaffold(containerColor = Color(0xFFF4F8FC), topBar = {
        CenterAlignedTopAppBar(
            title = { Text("ALAA AI VIDEO MAKER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
            navigationIcon = { if (page != "home" && page != "account") IconButton(onClick = { page = "home" }) { Icon(Icons.Default.ArrowBack, "رجوع", tint = Color.White) } },
            actions = { if (token != null) TextButton(onClick = {
                prefs.edit().remove("access_token").remove("user_id").apply()
                token = null; userId = null; page = "account"
            }) { Text("خروج", color = Color.White) } },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Navy)
        )
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (page) {
                "account" -> {
                    Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("حسابك على كل أجهزتك", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("أنشئ حساباً أو سجّل الدخول للوصول إلى شخصياتك ومشاريعك من أي هاتف.", color = Color.White)
                        }
                    }
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("كلمة المرور (6 أحرف على الأقل)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(enabled = !busy && email.contains("@") && password.length >= 6, onClick = {
                        backgroundWork {
                            val data = if (register) Cloud.signUp(email.trim(), password) else Cloud.signIn(email.trim(), password)
                            val newToken = data.optString("access_token")
                            val newUser = data.optJSONObject("user") ?: JSONObject()
                            val newId = newUser.optString("id")
                            if (newToken.isBlank() || newId.isBlank()) {
                                if (register) "تم إنشاء الحساب. تحقق من بريدك الإلكتروني ثم سجّل الدخول." else throw Exception("لم يتم استلام جلسة الدخول")
                            } else {
                                prefs.edit().putString("access_token", newToken).putString("user_id", newId).putString("email", email.trim()).apply()
                                (context as Activity).runOnUiThread { token = newToken; userId = newId; page = "home" }
                                if (register) "تم إنشاء الحساب وتسجيل الدخول" else "تم تسجيل الدخول بنجاح"
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(if (busy) "يرجى الانتظار..." else if (register) "إنشاء حساب" else "تسجيل الدخول") }
                    TextButton(onClick = { register = !register }) { Text(if (register) "لدي حساب بالفعل — تسجيل الدخول" else "مستخدم جديد؟ إنشاء حساب") }
                    Text("إذا طلب Supabase تأكيد البريد، افتح رسالة التأكيد أولاً ثم سجّل الدخول.", color = Color(0xFF526579), fontSize = 12.sp)
                }
                "home" -> {
                    Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Movie, null, tint = Pale, modifier = Modifier.size(34.dp))
                            Text("استوديو صناعة الفيديو", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("الحساب: ${email}", color = Color.White.copy(alpha = .85f))
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("حالة المحرك المحلي", color = Navy, fontWeight = FontWeight.Bold)
                            Text(LocalEngine.loadStatus, color = Color(0xFF526579), fontSize = 13.sp)
                            Text("تحميل المكتبة لا يعني أن توليد الصور أصبح جاهزاً؛ ما زال يلزم إعداد نموذج متوافق وربط واجهة التوليد.", color = Color(0xFF526579), fontSize = 12.sp)
                        }
                    }
                    Text("وصف الفيديو", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp), placeholder = { Text("اكتب وصف المشهد والشخصيات والحركة...") })
                    Text("نوع المشروع", color = Navy, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { formats.forEach { item -> FilterChip(selected = format == item, onClick = { format = item }, label = { Text(item) }) } }
                    Text("مقاس الفيديو", color = Navy, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ratios.forEach { item -> FilterChip(selected = ratio == item, onClick = { ratio = item }, label = { Text(item) }) } }
                    Button(enabled = !busy && !prompt.isBlank(), onClick = {
                        backgroundWork { Cloud.saveProject(token!!, userId!!, prompt, format, ratio); "تم حفظ المشروع في حسابك السحابي" }
                    }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(if (busy) "جارٍ الحفظ..." else "حفظ المشروع سحابياً") }
                    OutlinedButton(onClick = { page = "characters" }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Person, null); Spacer(Modifier.width(8.dp)); Text("استوديو الشخصيات") }
                    OutlinedButton(enabled = !busy, onClick = {
                        backgroundWork {
                            val projects = Cloud.loadProjects(token!!, userId!!)
                            val lines = (0 until projects.length()).map { i ->
                                val p = projects.getJSONObject(i)
                                "• ${p.optString("title")} — ${p.optString("project_type")} (${p.optString("aspect_ratio")})\n${p.optString("prompt")}"
                            }
                            val result = if (lines.isEmpty()) "لا توجد مشاريع محفوظة بعد" else lines.joinToString("\n\n")
                            (context as Activity).runOnUiThread { cloudList = result; page = "projects" }
                            "تم تحميل مشاريع حسابك"
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("مشاريعي السحابية") }
                    Text("التوليد بالذكاء الاصطناعي لم يُفعّل بعد؛ هذه النسخة تضيف الحساب والحفظ السحابي.", color = Color(0xFF526579), fontSize = 12.sp)
                }
                "characters" -> {
                    Text("بطاقة الشخصية", color = Navy, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = characterName, onValueChange = { characterName = it }, label = { Text("اسم الشخصية") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = characterLook, onValueChange = { characterLook = it }, label = { Text("الشكل والملامح") }, modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp))
                    OutlinedTextField(value = characterClothes, onValueChange = { characterClothes = it }, label = { Text("الملابس والألوان") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = characterVoice, onValueChange = { characterVoice = it }, label = { Text("الصوت أو اللهجة") }, modifier = Modifier.fillMaxWidth())
                    Button(enabled = !busy && characterName.isNotBlank(), onClick = {
                        backgroundWork { Cloud.saveCharacter(token!!, userId!!, characterName, characterLook, characterClothes, characterVoice); "تم حفظ الشخصية في حسابك السحابي" }
                    }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(if (busy) "جارٍ الحفظ..." else "حفظ الشخصية سحابياً") }
                    OutlinedButton(enabled = !busy, onClick = {
                        backgroundWork {
                            val chars = Cloud.loadCharacters(token!!, userId!!)
                            val lines = (0 until chars.length()).map { i ->
                                val c = chars.getJSONObject(i)
                                "• ${c.optString("name")}\n${c.optString("look")}\n${c.optString("clothes")}\n${c.optString("voice")}"
                            }
                            val result = if (lines.isEmpty()) "لا توجد شخصيات محفوظة بعد" else lines.joinToString("\n\n")
                            (context as Activity).runOnUiThread { cloudList = result; page = "characters_list" }
                            "تم تحميل شخصيات حسابك"
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("عرض شخصياتي السحابية") }
                }
                "projects", "characters_list" -> {
                    Text(if (page == "projects") "مشاريعي" else "شخصياتي", color = Navy, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(cloudList, color = Navy)
                }
            }
        }
    }
}
