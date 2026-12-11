package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.StudioTextOutputCard
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalPurple
import com.example.viewmodel.StudioTextState
import com.example.viewmodel.StudiosViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WritingCodingScreen(
    viewModel: StudiosViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val state by viewModel.writingCodingState.collectAsStateWithLifecycle()
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Writing, 1 = Coding

    val writingTypes = listOf("مقال احترافي", "بريد رسمي", "محتوى تسويقي", "تلخيص ذكي", "تدقيق لغوي")
    val codingTasks = listOf("كتابة كود جديد", "تصحيح الأخطاء", "شرح الكود", "تحسين الأداء")
    val codeLanguages = listOf("Kotlin", "Python", "TypeScript", "JavaScript", "SQL", "Dart")

    var selectedWritingType by remember { mutableStateOf(writingTypes.first()) }
    var selectedCodingTask by remember { mutableStateOf(codingTasks.first()) }
    var selectedLanguage by remember { mutableStateOf(codeLanguages.first()) }
    var promptInput by remember { mutableStateOf("") }

    val isCoding = modeTab == 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        StudioTopBar(
            title = "الكتابة والبرمجة",
            subtitle = "صياغة محتوى إبداعي • بناء ومراجعة الأكواد",
            onBack = onBack
        )

        TabRow(
            selectedTabIndex = modeTab,
            containerColor = ObsidianSurface,
            contentColor = RoyalGold,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[modeTab]),
                    color = if (isCoding) RoyalPurple else RoyalGold
                )
            }
        ) {
            Tab(
                selected = modeTab == 0,
                onClick = { modeTab = 0 },
                text = { Text("الكتابة الذكية", fontWeight = FontWeight.SemiBold) },
                icon = { Icon(Icons.Rounded.EditNote, contentDescription = null) }
            )
            Tab(
                selected = modeTab == 1,
                onClick = { modeTab = 1 },
                text = { Text("استوديو البرمجة", fontWeight = FontWeight.SemiBold) },
                icon = { Icon(Icons.Rounded.Code, contentDescription = null) }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = if (isCoding) "نوع المهمة البرمجية" else "قالب الكتابة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = if (isCoding) codingTasks else writingTypes
                    options.forEach { opt ->
                        val selected = if (isCoding) selectedCodingTask == opt else selectedWritingType == opt
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (isCoding) selectedCodingTask = opt else selectedWritingType = opt
                            },
                            label = { Text(opt) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (isCoding) PurpleContainer else GoldContainer,
                                selectedLabelColor = if (isCoding) LuminousViolet else BrightGold
                            )
                        )
                    }
                }
            }

            if (isCoding) {
                item {
                    Text(
                        text = "لغة البرمجة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        codeLanguages.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { selectedLanguage = lang },
                                label = { Text(lang) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = BrightGold
                                )
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    label = {
                        Text(if (isCoding) "صف الميزة المطلوبة أو الصق الكود هنا" else "موضوع الكتابة أو النص المراد تحسينه")
                    },
                    placeholder = {
                        Text(
                            if (isCoding) "مثال: أنشئ دالة Kotlin للتحقق من صحة البريد الإلكتروني"
                            else "مثال: اكتب مقالاً احترافياً عن مستقبل الذكاء الاصطناعي في التعليم"
                        )
                    },
                    minLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isCoding) RoyalPurple else RoyalGold,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("writing_coding_input")
                )
            }

            item {
                Button(
                    onClick = {
                        viewModel.runWritingOrCoding(
                            isCodingMode = isCoding,
                            subType = if (isCoding) selectedCodingTask else selectedWritingType,
                            promptInput = promptInput,
                            codeLanguage = selectedLanguage
                        )
                    },
                    enabled = promptInput.isNotBlank() && state !is StudioTextState.Loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCoding) RoyalPurple else RoyalGold,
                        contentColor = if (isCoding) MaterialTheme.colorScheme.onSecondary else ObsidianBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("writing_coding_submit")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCoding) "توليد وتحليل الكود" else "إنشاء النص الآن",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item {
                StudioTextOutputCard(
                    state = state,
                    idleHint = if (isCoding) "اختر لغة البرمجة واطلب كوداً أو الصق كوداً لتصحيحه وشرحه."
                    else "اختر قالب الكتابة واكتب الفكرة لنصيغها بأسلوب عربي رفيع.",
                    loadingLabel = if (isCoding) "جارٍ كتابة الكود ومراجعته..." else "جارٍ صياغة المحتوى...",
                    isMonospaceLtr = isCoding,
                    onCopied = { onShowMessage("تم النسخ إلى الحافظة") },
                    onSaveClick = { result ->
                        viewModel.saveCreationToCloud(
                            creationType = if (isCoding) "code" else "writing",
                            title = if (isCoding) "$selectedLanguage: $selectedCodingTask" else selectedWritingType,
                            prompt = promptInput,
                            resultSummary = result
                        )
                    }
                )
            }
        }
    }
}
