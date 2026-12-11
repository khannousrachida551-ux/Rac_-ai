package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalPurple

@Composable
fun StudiosHubScreen(onOpenStudio: (String) -> Unit) {
    val studioItems = listOf(
        StudioTile(
            id = "media",
            title = "إنشاء الصور ومخرج الفيديو",
            subtitle = "توليد وتعديل الصور بـ Nano Banana وتصميم مشاهد الفيديو السينمائية",
            icon = Icons.Rounded.MovieCreation,
            accentColor = RoyalGold,
            badge = "مرئي"
        ),
        StudioTile(
            id = "voice",
            title = "الصوت والترجمة الفورية",
            subtitle = "إملاء صوتي مباشر، تحليل الملفات الصوتية، والترجمة والنطق الصوتي",
            icon = Icons.Rounded.Translate,
            accentColor = RoyalPurple,
            badge = "صوتي"
        ),
        StudioTile(
            id = "writing",
            title = "الكتابة الإبداعية والبرمجة",
            subtitle = "صياغة المقالات والرسائل وتوليد وتصحيح الأكواد البرمجية",
            icon = Icons.Rounded.Code,
            accentColor = BrightGold,
            badge = "إنتاجية"
        ),
        StudioTile(
            id = "pdf",
            title = "محلل مستندات PDF",
            subtitle = "تلخيص المستندات، استخراج النقاط الأساسية، والإجابة عن أسئلتك",
            icon = Icons.Rounded.PictureAsPdf,
            accentColor = LuminousViolet,
            badge = "مستندات"
        ),
        StudioTile(
            id = "education",
            title = "التعليم والاختبارات التفاعلية",
            subtitle = "معلم ذكي يشرح المفاهيم وينشئ اختبارات تفاعلية مع التقييم",
            icon = Icons.Rounded.School,
            accentColor = RoyalGold,
            badge = "تعليم"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        StudioTopBar(
            title = "استوديوهات RAC AI",
            subtitle = "أدوات متخصصة لكل مهمة إبداعية وتعليمية"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(studioItems, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenStudio(item.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(item.accentColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = item.accentColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = "فتح",
                            tint = RoyalGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
