package com.alaa.aivideomaker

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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue = Color(0xFF1976D2)
private val Cyan = Color(0xFF29B6F6)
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
    var prompt by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("موشن جرافيك 2D") }
    var ratio by remember { mutableStateOf("9:16") }
    val formats = listOf("موشن جرافيك 2D", "إعلان", "قصة قصيرة")
    val ratios = listOf("9:16", "16:9", "1:1")
    Scaffold(containerColor = Color(0xFFF4F8FC), topBar = {
        CenterAlignedTopAppBar(
            title = { Text("ALAA AI VIDEO MAKER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Navy)
        )
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Movie, null, tint = Pale, modifier = Modifier.size(34.dp))
                    Text("استوديو صناعة الفيديو", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("اكتب فكرتك وجهّز مشروعك الإبداعي في مكان واحد.", color = Color.White.copy(alpha = .85f))
                }
            }
            Text("وصف الفيديو", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp), placeholder = { Text("اكتب وصف المشهد والشخصيات والحركة...") }, shape = RoundedCornerShape(16.dp))
            Text("نوع المشروع", color = Navy, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                formats.forEach { item -> FilterChip(selected = format == item, onClick = { format = item }, label = { Text(item) }) }
            }
            Text("مقاس الفيديو", color = Navy, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ratios.forEach { item -> FilterChip(selected = ratio == item, onClick = { ratio = item }, label = { Text(item) }) }
            }
            Button(onClick = { Toast.makeText(context, "هذه نسخة تأسيسية؛ محرك التوليد المحلي لم يُدمج بعد.", Toast.LENGTH_LONG).show() }, modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.AutoAwesome, null); Spacer(Modifier.width(8.dp)); Text("إنشاء مشروع", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = { Toast.makeText(context, "سيتم إضافة مولّد الشخصيات في مرحلة التطوير التالية.", Toast.LENGTH_LONG).show() }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.Person, null); Spacer(Modifier.width(8.dp)); Text("استوديو الشخصيات")
            }
            Text("تنبيه: التوليد بالذكاء الاصطناعي غير مفعّل في هذه النسخة بعد.", color = Color(0xFF526579), fontSize = 12.sp)
        }
    }
}
