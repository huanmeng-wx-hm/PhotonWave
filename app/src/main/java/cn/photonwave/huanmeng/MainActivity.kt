package cn.photonwave.huanmeng

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    EditorPlaceholder()
                }
            }
        }
    }
}

/**
 * v0.1 占位屏。
 * TODO: 换成 EditorScreen（打开音频 → 波形 → 选区 → 标记 → 效果 → 导出）。
 * 见 docs/架构设计.md 与 docs/标记点设计.md。
 */
@Composable
private fun EditorPlaceholder() {
    Column(modifier = Modifier.padding(24.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.err_no_audio),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
