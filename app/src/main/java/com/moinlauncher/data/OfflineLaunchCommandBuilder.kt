package com.moinlauncher.data.launch

import com.moinlauncher.data.model.GameInstance
import com.moinlauncher.data.model.ModLoaderType
import com.moinlauncher.data.model.OfflineAccount

object OfflineLaunchCommandBuilder {
    fun build(
        javaBinary: String,
        gameDir: String,
        assetsDir: String,
        classpath: String,
        instance: GameInstance,
        account: OfflineAccount
    ): List<String> {
        val args = mutableListOf(
            javaBinary,
            "-Xmx${instance.ramMb}M",
            "-Xms${(instance.ramMb / 2).coerceAtLeast(512)}M",
            "-Dmoin.renderer=${instance.renderer}",
            "-Djava.library.path=$gameDir/natives"
        )
        if (instance.customJvmArgs.isNotBlank()) {
            args.addAll(instance.customJvmArgs.trim().split(Regex("\s+")))
        }
        args.addAll(listOf("-cp", classpath))
        val mainClass = when (instance.loaderType) {
            ModLoaderType.VANILLA -> "net.minecraft.client.main.Main"
            ModLoaderType.FABRIC -> "net.fabricmc.loader.impl.launch.knot.KnotClient"
        }
        args.add(mainClass)
        args.addAll(
            listOf(
                "--username", account.username,
                "--version", instance.minecraftVersion,
                "--gameDir", gameDir,
                "--assetsDir", assetsDir,
                "--uuid", account.uuid,
                "--accessToken", account.accessToken,
                "--userType", "legacy"
            )
        )
        return args
    }
}
