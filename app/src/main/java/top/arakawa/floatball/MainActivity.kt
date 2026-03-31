package top.arakawa.floatball

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.arakawa.floatball.ui.theme.FloatBallTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FloatBallTheme {
                FloatBallHome(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                )
            }
        }
    }
}

@Composable
fun FloatBallHome(modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var permissionGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var serviceRunning by remember { mutableStateOf(FloatBallOverlayService.isRunning) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        permissionGranted = Settings.canDrawOverlays(context)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Compose 悬浮球 Demo",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = if (permissionGranted) {
                "悬浮窗权限已开启，可以直接启动服务。"
            } else {
                "需要先授权悬浮窗权限，服务才能显示悬浮球。"
            },
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = if (serviceRunning) "服务状态：运行中" else "服务状态：未启动",
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium
        )
        Button(
            onClick = {
                if (permissionGranted) {
                    FloatBallOverlayService.start(context)
                    serviceRunning = true
                } else {
                    permissionLauncher.launch(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }
            },
            modifier = Modifier
                .padding(top = 24.dp)
                .fillMaxWidth()
        ) {
            Text(if (permissionGranted) "启动悬浮球服务" else "申请权限并启动")
        }
        TextButton(
            onClick = {
                FloatBallOverlayService.stop(context)
                serviceRunning = false
            },
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text("停止服务")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    FloatBallTheme {
        FloatBallHome()
    }
}
