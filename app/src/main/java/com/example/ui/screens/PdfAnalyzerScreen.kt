package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.MediaUtils
import com.example.ui.components.StudioTextOutputCard
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.viewmodel.StudioTextState
import com.example.viewmodel.StudiosViewModel
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfAnalyzerScreen(
    viewModel: StudiosViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val state by viewModel.pdfAnalysisState.collectAsStateWithLifecycle()

    var pdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pdfName by remember { mutableStateOf<String?>(null) }

    val actions = listOf("تلخيص شامل", "استخراج النقاط الرئيسية", "بطاقات مراجعة", "استخراج المصطلحات")
    var selectedAction by remember { mutableStateOf(actions.first()) }
    var customQuestion by remember { mutableStateOf("") }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                val bytes = MediaUtils.readBytesWithinLimit(context, uri)
                if (bytes != null) {
                    pdfBytes = bytes
                    pdfName = MediaUtils.getFileName(context, uri)
                } else {
                    onShowMessage("حجم ملف PDF يتجاوز الحد المسموح (18 ميجابايت)")
                }
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        StudioTopBar(
            title = "محلل ملفات PDF",
            subtitle = "قراءة ذكية • تلخيص واستخراج أسئلة من المستندات",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(
                        1.dp,
                        if (pdfBytes != null) RoyalGold.copy(alpha = 0.6f) else ObsidianBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = "ملف PDF",
                            tint = if (pdfBytes != null) RoyalGold else LuminousViolet,
                            modifier = Modifier.size(40.dp)
                        )
                        if (pdfBytes != null && pdfName != null) {
                            val sizeMb = String.format(Locale.US, "%.2f MB", pdfBytes!!.size / (1024.0 * 1024.0))
                            Text(
                                text = pdfName!!,
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "جاهز للتحليل ($sizeMb)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "اختر ملف PDF لتحليله عبر Gemini",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "الحد الأقصى لحجم الملف 18 ميجابايت",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            border = BorderStroke(1.dp, RoyalGold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pick_pdf_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (pdfBytes == null) "اختيار ملف PDF" else "تغيير الملف",
                                color = BrightGold,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "نوع التحليل المطلوب",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    actions.forEach { act ->
                        FilterChip(
                            selected = selectedAction == act,
                            onClick = { selectedAction = act },
                            label = { Text(act) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = BrightGold
                            )
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = customQuestion,
                    onValueChange = { customQuestion = it },
                    label = { Text("سؤال محدد حول المستند (اختياري)") },
                    placeholder = { Text("مثال: ما هي أهم التوصيات المالية في الفصل الثالث؟") },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Button(
                    onClick = {
                        val bytes = pdfBytes ?: return@Button
                        viewModel.analyzePdf(bytes, selectedAction, customQuestion)
                    },
                    enabled = pdfBytes != null && state !is StudioTextState.Loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("analyze_pdf_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تحليل المستند الآن", fontWeight = FontWeight.Bold)
                }
            }

            item {
                StudioTextOutputCard(
                    state = state,
                    idleHint = "ارفع أي مستند PDF (بحث، عقد، كتاب، محاضرة) وسيتولى Gemini قراءته وتحليله بالعربية.",
                    loadingLabel = "جارٍ قراءة وتحليل ملف PDF...",
                    onCopied = { onShowMessage("تم نسخ التحليل") },
                    onSaveClick = { result ->
                        viewModel.saveCreationToCloud(
                            creationType = "pdf_analysis",
                            title = pdfName ?: "تحليل PDF",
                            prompt = "$selectedAction ${customQuestion.trim()}".trim(),
                            resultSummary = result
                        )
                    }
                )
            }
        }
    }
}
