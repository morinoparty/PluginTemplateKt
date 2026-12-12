/*
 * Written in 2026 by Nikomaru <nikomaru@nikomaru.dev>
 *
 * To the extent possible under law, the author(s) have dedicated all copyright and related and neighboring rights to this software to the public domain worldwide.This software is distributed without any warranty.
 *
 * You should have received a copy of the CC0 Public Domain Dedication along with this software.
 * If not, see <http://creativecommons.org/publicdomain/zero/1.0/>.
 */

package party.morino.pluginname.paper.commands

import io.papermc.paper.command.brigadier.CommandSourceStack
import org.bukkit.command.CommandSender
import org.bukkit.plugin.java.JavaPlugin
import org.incendo.cloud.CommandManager
import org.incendo.cloud.SenderMapper
import org.incendo.cloud.execution.ExecutionCoordinator
import org.incendo.cloud.paper.LegacyPaperCommandManager
import org.incendo.cloud.paper.PaperCommandManager

/**
 * サーバーに合った Cloud のコマンドマネージャーを作る
 *
 * 通常は Paper のコマンド API (Brigadier) を使う [PaperCommandManager] を作る。
 * cloud-paper 2.0.1 は Minecraft 26.4 で削除された NMS クラス (`ArgumentTypeInfos`) を
 * 初期化時に参照するため、そのクラスが無いサーバーでは Bukkit のコマンドマップに登録する
 * [LegacyPaperCommandManager] を使う (送信者は [BukkitCommandSourceStack] で包む)。
 * どちらの場合も [CommandSourceStack] を送信者とするため、コマンドの実装は変えなくてよい。
 */
object CommandManagerFactory {
    // cloud-paper の Brigadier 連携が初期化時に参照する NMS クラス
    private const val NMS_ARGUMENT_TYPE_REGISTRY = "net.minecraft.commands.synchronization.ArgumentTypeInfos"

    /**
     * プラグインの有効化中に、コマンドマネージャーを作る
     *
     * どちらのマネージャーもプラグインの有効化中に作る必要があるため、
     * [JavaPlugin.onEnable] (MCCoroutine では最初の中断より前) から呼ぶこと。
     *
     * @param plugin コマンドを登録するプラグイン
     * @return 送信者を [CommandSourceStack] とするコマンドマネージャー
     */
    @Suppress("UnstableApiUsage")
    fun create(plugin: JavaPlugin): CommandManager<CommandSourceStack> {
        if (hasBrigadierSupport(plugin)) {
            return PaperCommandManager
                .builder()
                .executionCoordinator(ExecutionCoordinator.asyncCoordinator())
                .buildOnEnable(plugin)
        }

        // TODO(Incendo/cloud-minecraft#175): cloud-minecraft が Minecraft 26.4 に対応したら、
        //  このフォールバックと BukkitCommandSourceStack を削除して PaperCommandManager だけを使う
        //  https://github.com/Incendo/cloud-minecraft/pull/175
        plugin.logger.warning(
            "This server has no Brigadier argument type registry that Cloud supports. " +
                "Registering commands through the Bukkit command map instead.",
        )
        return LegacyPaperCommandManager(
            plugin,
            ExecutionCoordinator.asyncCoordinator(),
            SenderMapper.create<CommandSender, CommandSourceStack>(
                { sender -> BukkitCommandSourceStack(sender) },
                { stack -> stack.sender },
            ),
        )
    }

    /**
     * cloud-paper の Brigadier 連携が参照する NMS クラスがサーバーにあるかを調べる
     *
     * クラスを初期化せずに存在だけを確かめる (サーバーのクラスローダーから探す)。
     */
    private fun hasBrigadierSupport(plugin: JavaPlugin): Boolean =
        runCatching {
            Class.forName(NMS_ARGUMENT_TYPE_REGISTRY, false, plugin.server.javaClass.classLoader)
        }.isSuccess
}
