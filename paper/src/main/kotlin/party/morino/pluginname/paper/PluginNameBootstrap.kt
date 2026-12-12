/*
 * Written in 2026 by Nikomaru <nikomaru@nikomaru.dev>
 *
 * To the extent possible under law, the author(s) have dedicated all copyright and related and neighboring rights to this software to the public domain worldwide.This software is distributed without any warranty.
 *
 * You should have received a copy of the CC0 Public Domain Dedication along with this software.
 * If not, see <http://creativecommons.org/publicdomain/zero/1.0/>.
 */

package party.morino.pluginname.paper

import io.papermc.paper.plugin.bootstrap.BootstrapContext
import io.papermc.paper.plugin.bootstrap.PluginBootstrap
import io.papermc.paper.plugin.bootstrap.PluginProviderContext
import org.bukkit.plugin.java.JavaPlugin

@Suppress("unused", "UnstableApiUsage")
class PluginNameBootstrap : PluginBootstrap {

    override fun bootstrap(context: BootstrapContext) {
        // コマンドは PluginName#onEnableAsync で登録する。
        // Minecraft 26.4 では Bukkit のコマンドマップに登録するため、プラグインのインスタンスが必要になる
        // (party.morino.pluginname.paper.commands.CommandManagerFactory を参照)
        bootstrapped = true
    }

    override fun createPlugin(context: PluginProviderContext): JavaPlugin {
        return PluginName()
    }

    companion object {
        /**
         * 実際の Paper サーバーで bootstrap が実行されたかどうか
         *
         * MockBukkit のテストでは bootstrap が実行されず、Cloud のコマンドマネージャーも作れないため、
         * PluginName はこの値が false のときコマンドの登録を省略する。
         */
        @Volatile
        var bootstrapped: Boolean = false
            private set
    }
}
