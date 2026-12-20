package com.alaa.aivideomaker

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue = Color(0xFF1976D2)
private val Navy = Color(0xFF0A2855)
private val Pale = Color(0xFF4FC3F7)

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
    var page by remember { mutableStateOf("home") }
    var prompt by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("موشن جرافيك 2D") }
    var ratio by remember { mutableStateOf("9:16") }
    var characterName by remember { mutableStateOf(context.getSharedPreferences("alaa_studio", Context.MODE_PRIVATE).getString("character_name", "") ?: "") }
    var characterLook by remember { mutableStateOf(context.getSharedPreferences("alaa_studio", Context.MODE_PRIVATE).getString("character_look", "") ?: "") }
    var characterClothes by remember { mutableStateOf(context.getSharedPreferences("alaa_studio", Context.MODE_PRIVATE).getString("character_clothes", "") ?: "") }
    var characterVoice by remember { mutableStateOf(context.getSharedPreferences("alaa_studio", Context.MODE_PRIVATE).getString("character_voice", "") ?: "") }
    val formats = listOf("موشن جرافيك 2D", "إعلان", "قصة قصيرة")
    val ratios = listOf("9:16", "16:9", "1:1")

    Scaffold(containerColor = Color(0xFFF4F8FC), topBar = {
        CenterAlignedTopAppBar(
            title = { Text(if (page == "home") "ALAA AI VIDEO MAKER" else "استوديو الشخصيات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            navigationIcon = { if (page != "home") IconButton(onClick = { page = "home" }) { Icon(Icons.Default.ArrowBack, "رجوع", tint = Color.White) } },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Navy)
        )
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (page == "home") {
                Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Movie, null, tint = Pale, modifier = Modifier.size(34.dp))
                        Text("استوديو صناعة الفيديو", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("جهّز فكرة الفيديو وشخصياته في مكان واحد.", color = Color.White.copy(alpha = .85f))
                    }
                }
                Text("وصف الفيديو", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp), placeholder = { Text("اكتب وصف المشهد والشخصيات والحركة...") }, shape = RoundedCornerShape(16.dp))
                Text("نوع المشروع", color = Navy, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { formats.forEach { item -> FilterChip(selected = format == item, onClick = { format = item }, label = { Text(item) }) } }
                Text("مقاس الفيديو", color = Navy, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ratios.forEach { item -> FilterChip(selected = ratio == item, onClick = { ratio = item }, label = { Text(item) }) } }
                Button(onClick = { Toast.makeText(context, if (prompt.isBlank()) "اكتب وصف الفيديو أولاً" else "تم تجهيز بيانات المشروع. محرك التوليد لم يُفعّل بعد.", Toast.LENGTH_LONG).show() }, modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Default.AutoAwesome, null); Spacer(Modifier.width(8.dp)); Text("إنشاء مشروع", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { page = "characters" }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Default.Person, null); Spacer(Modifier.width(8.dp)); Text("استوديو الشخصيات")
                }
                Text("التوليد بالذكاء الاصطناعي سيُضاف بعد تجهيز المحرك المحلي.", color = Color(0xFF526579), fontSize = 12.sp)
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("بطاقة الشخصية", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("احفظ مواصفات ثابتة للشخصية لاستخدامها لاحقاً في المشاهد.", color = Color.White.copy(alpha = .85f))
                    }
                }
                OutlinedTextField(value = characterName, onValueChange = { characterName = it }, label = { Text("اسم الشخصية") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), singleLine = true)
                OutlinedTextField(value = characterLook, onValueChange = { characterLook = it }, label = { Text("الشكل والملامح") }, placeholder = { Text("العمر التقريبي، الشعر، الوجه، الطول، أسلوب الرسم...") }, modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = characterClothes, onValueChange = { characterClothes = it }, label = { Text("الملابس والألوان") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = characterVoice, onValueChange = { characterVoice = it }, label = { Text("الصوت أو اللهجة (اختياري)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                Button(onClick = {
                    context.getSharedPreferences("alaa_studio", Context.MODE_PRIVATE).edit()
                        .putString("character_name", characterName)
                        .putString("character_look", characterLook)
                        .putString("character_clothes", characterClothes)
                        .putString("character_voice", characterVoice)
                        .apply()
                    Toast.makeText(context, "تم حفظ بطاقة الشخصية على الهاتف", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue), shape = RoundedCornerShape(16.dp)) {
                    Text("حفظ الشخصية على الهاتف", fontWeight = FontWeight.Bold)
                }
                Text("هذه المرحلة تحفظ مواصفات الشخصية محلياً فقط؛ إنشاء صورتها بالذكاء الاصطناعي وربطها بالمشاهد هو العمل التالي.", color = Color(0xFF526579), fontSize = 12.sp)
            }
        }
    }
}
