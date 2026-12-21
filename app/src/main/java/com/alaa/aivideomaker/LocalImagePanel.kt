package com.alaa.aivideomaker

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.concurrent.Executors

@Composable
fun LocalImagePanel() {
    val context = LocalContext.current
    var modelUri by remember { mutableStateOf<Uri?>(null) }
    var modelName by remember { mutableStateOf("لم يتم اختيار نموذج") }
    var prompt by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("اختر نموذجاً متوافقاً مع stable-diffusion.cpp من ملفات الهاتف.") }
    var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            modelUri = uri
            modelName = uri.lastPathSegment?.substringAfterLast('/') ?: "ملف النموذج المحدد"
            status = "تم اختيار الملف. تأكد أنه نموذج مدعوم، وليس ملف صورة أو ملفاً مضغوطاً."
            preview = null
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("توليد صورة بالمحرك المحلي", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color(0xFF0A2855))
            Text("يعمل محلياً على الهاتف بعد اختيار ملف نموذج متوافق. قد يستغرق التوليد وقتاً طويلاً.", fontSize = 12.sp)
            OutlinedButton(
                enabled = !working,
                onClick = { picker.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("اختيار ملف النموذج") }
            Text(modelName, fontSize = 12.sp)
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("وصف الصورة") },
                placeholder = { Text("مثال: شخصية كرتونية ثلاثية الأبعاد...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            Button(
                enabled = !working && modelUri != null && prompt.isNotBlank(),
                onClick = {
                    val selected = modelUri ?: return@Button
                    val description = prompt.trim()
                    working = true
                    status = "جارٍ تجهيز النموذج وبدء التوليد..."
                    executor.execute {
                        try {
                            val file = File(context.filesDir, "selected-local-model.bin")
                            context.contentResolver.openInputStream(selected).use { input ->
                                requireNotNull(input) { "تعذر قراءة ملف النموذج." }
                                file.outputStream().use { output -> input.copyTo(output) }
                            }
                            require(file.length() > 0L) { "ملف النموذج فارغ." }
                            val bitmap = NativeImageEngine().generateBitmap(
                                modelPath = file.absolutePath,
                                prompt = description,
                                width = 512,
                                height = 512,
                                steps = 20,
                                threads = 2
                            )
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                preview = bitmap
                                status = "اكتمل توليد الصورة على الجهاز."
                                working = false
                            }
                        } catch (e: Exception) {
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                status = "تعذر التوليد: ${e.message ?: "خطأ غير معروف"}. تحقق من توافق النموذج وذاكرة الهاتف."
                                working = false
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text(if (working) "جارٍ التوليد..." else "توليد الصورة") }
            if (working) { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            Text(status, fontSize = 12.sp)
            preview?.let { bitmap ->
                Image(bitmap = bitmap.asImageBitmap(), contentDescription = "الصورة المولدة", modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp))
            }
        }
    }
}
