package com.moinlauncher

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.moinlauncher.data.launch.OfflineLaunchCommandBuilder
import com.moinlauncher.data.model.GameInstance
import com.moinlauncher.data.model.ModLoaderType
import com.moinlauncher.data.model.OfflineAccount

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MoinApplication
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                MoinLauncherOfflineApp(app)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoinLauncherOfflineApp(app: MoinApplication) {
    var selectedNav by remember { mutableIntStateOf(0) }
    val instances by app.instanceRepository.instances.collectAsState()
    val selectedInstanceId by app.instanceRepository.selectedInstanceId.collectAsState()
    val accounts by app.accountRepository.accounts.collectAsState()
    val activeAccountId by app.accountRepository.activeAccountId.collectAsState()
    val layouts by app.controlLayoutRepository.layouts.collectAsState()
    val activeLayoutName by app.controlLayoutRepository.activeLayoutName.collectAsState()

    val activeInstance = instances.find { it.id == selectedInstanceId }
    val activeAccount = accounts.find { it.id == activeAccountId }

    NavigationSuiteScaffoldLayout(
        selectedNav = selectedNav,
        onSelectNav = { selectedNav = it },
        topTitle = "MoinLauncher • Offline",
        activeAccount = activeAccount
    ) {
        when (selectedNav) {
            0 -> PlayScreen(
                instance = activeInstance,
                account = activeAccount,
                activeLayout = activeLayoutName
            )
            1 -> InstancesScreen(
                app = app,
                instances = instances,
                selectedId = selectedInstanceId
            )
            2 -> ControlsScreen(
                app = app,
                layouts = layouts,
                activeLayoutName = activeLayoutName
            )
            3 -> OfflineAccountsScreen(
                app = app,
                accounts = accounts,
                activeAccountId = activeAccountId
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NavigationSuiteScaffoldLayout(
    selectedNav: Int,
    onSelectNav: (Int) -> Unit,
    topTitle: String,
    activeAccount: OfflineAccount?,
    content: @Composable () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        NavigationRail {
            NavigationRailItem(
                selected = selectedNav == 0,
                onClick = { onSelectNav(0) },
                icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Launch") },
                label = { Text("Launch") }
            )
            NavigationRailItem(
                selected = selectedNav == 1,
                onClick = { onSelectNav(1) },
                icon = { Icon(Icons.Default.Layers, contentDescription = "Instances") },
                label = { Text("Instances") }
            )
            NavigationRailItem(
                selected = selectedNav == 2,
                onClick = { onSelectNav(2) },
                icon = { Icon(Icons.Default.Gamepad, contentDescription = "Controls") },
                label = { Text("Controls") }
            )
            NavigationRailItem(
                selected = selectedNav == 3,
                onClick = { onSelectNav(3) },
                icon = { Icon(Icons.Default.Person, contentDescription = "Offline") },
                label = { Text("Offline") }
            )
        }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(topTitle) },
                    actions = {
                        Text(
                            text = activeAccount?.username ?: "No Offline Account",
                            modifier = Modifier.padding(end = 16.dp),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun PlayScreen(
    instance: GameInstance?,
    account: OfflineAccount?,
    activeLayout: String?
) {
    var commandPreview by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Launch Dashboard", style = MaterialTheme.typography.headlineSmall)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Instance: ${instance?.name ?: "None"}")
                Text("Loader: ${instance?.loaderType ?: "-"} • MC ${instance?.minecraftVersion ?: "-"}")
                Text("RAM: ${instance?.ramMb ?: 0} MB • Renderer: ${instance?.renderer ?: "-"}")
                Text("Control Layout: ${instance?.controlLayoutName ?: activeLayout ?: "Default"}")
                Text("Offline Account: ${account?.username ?: "Add one in Offline tab"}")
            }
        }

        Button(
            onClick = {
                if (instance != null && account != null) {
                    commandPreview = OfflineLaunchCommandBuilder.build(
                        javaBinary = "java",
                        gameDir = "/sdcard/MoinLauncher/instances/${instance.id}",
                        assetsDir = "/sdcard/MoinLauncher/assets",
                        classpath = "libraries/*:minecraft.jar",
                        instance = instance,
                        account = account
                    ).joinToString(" ")
                }
            },
            enabled = instance != null && account != null
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Generate Offline Launch Command")
        }

        if (commandPreview.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(commandPreview, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun InstancesScreen(
    app: MoinApplication,
    instances: List<GameInstance>,
    selectedId: String?
) {
    var name by remember { mutableStateOf("") }
    var version by remember { mutableStateOf("1.21.1") }
    var loader by remember { mutableStateOf(ModLoaderType.VANILLA) }
    var fabricVer by remember { mutableStateOf("0.16.5") }
    var ram by remember { mutableStateOf(2048f) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Instances (Vanilla & Fabric)", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("MC Version") }, modifier = Modifier.width(140.dp), singleLine = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = loader == ModLoaderType.VANILLA, onClick = { loader = ModLoaderType.VANILLA }, label = { Text("Vanilla") })
            FilterChip(selected = loader == ModLoaderType.FABRIC, onClick = { loader = ModLoaderType.FABRIC }, label = { Text("Fabric") })
            if (loader == ModLoaderType.FABRIC) {
                OutlinedTextField(value = fabricVer, onValueChange = { fabricVer = it }, label = { Text("Fabric Loader") }, modifier = Modifier.width(150.dp), singleLine = true)
            }
        }
        Text("RAM: ${ram.toInt()} MB")
        Slider(value = ram, onValueChange = { ram = it }, valueRange = 512f..8192f)
        Button(onClick = {
            app.instanceRepository.createInstance(
                name = name,
                minecraftVersion = version,
                loaderType = loader,
                fabricLoaderVersion = if (loader == ModLoaderType.FABRIC) fabricVer else null,
                ramMb = ram.toInt()
            )
            name = ""
        }) {
            Text("Create Instance")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(instances) { inst ->
                Card(
                    onClick = { app.instanceRepository.selectInstance(inst.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("${inst.name} ${if (inst.id == selectedId) "(Selected)" else ""}")
                            Text("${inst.loaderType} • ${inst.minecraftVersion} • ${inst.ramMb}MB", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { app.instanceRepository.removeInstance(inst.id) }) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlsScreen(
    app: MoinApplication,
    layouts: List<com.moinlauncher.data.model.ControlLayout>,
    activeLayoutName: String?
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                    ?: error("Unable to read file")
                val fileName = uri.lastPathSegment?.substringAfterLast('/')?.removeSuffix(".json") ?: "Layout"
                val parsed = app.controlLayoutRepository.importLayout(fileName, raw).getOrThrow()
                status = "Imported '${parsed.name}' (${parsed.format}, ${parsed.buttons.size} buttons)"
            }.onFailure {
                status = "Import failed: ${it.message}"
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Control Layouts (Legacy & Zalith 2)", style = MaterialTheme.typography.headlineSmall)
        Button(onClick = { picker.launch(arrayOf("application/json", "*/*")) }) {
            Text("Import Layout JSON")
        }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(layouts) { layout ->
                Card(
                    onClick = { app.controlLayoutRepository.selectLayout(layout.name) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${layout.name} ${if (layout.name == activeLayoutName) "(Active)" else ""}")
                        Text("${layout.format} • ${layout.buttons.size} buttons", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineAccountsScreen(
    app: MoinApplication,
    accounts: List<OfflineAccount>,
    activeAccountId: String?
) {
    var username by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Offline Accounts", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(onClick = {
                if (username.isNotBlank()) {
                    app.accountRepository.addAccount(username)
                    username = ""
                }
            }) {
                Text("Add")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(accounts) { acc ->
                Card(
                    onClick = { app.accountRepository.selectAccount(acc.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("${acc.username} ${if (acc.id == activeAccountId) "(Active)" else ""}")
                            Text("UUID: ${acc.uuid}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { app.accountRepository.removeAccount(acc.id) }) {
                            Text("Remove")
                        }
                    }
                }
            }
        }
    }
}
