/*
 * Written in 2026 by Nikomaru <nikomaru@nikomaru.dev>
 *
 * To the extent possible under law, the author(s) have dedicated all copyright and related and neighboring rights to this software to the public domain worldwide.This software is distributed without any warranty.
 *
 * You should have received a copy of the CC0 Public Domain Dedication along with this software.
 * If not, see <http://creativecommons.org/publicdomain/zero/1.0/>.
 */

package party.morino.pluginname.paper.gametest

import party.morino.fukurou.FukurouConfig
import party.morino.fukurou.junit.GameServerExtension
import party.morino.fukurou.plugin.PluginSource
import party.morino.fukurou.server.Isolation
import party.morino.fukurou.server.ServerSpec
import party.morino.fukurou.server.ServerType
import party.morino.fukurou.server.paper.Paper
import party.morino.fukurou.server.paper.PaperChannel

/**
 * PluginName を入れた Paper サーバー
 *
 * `@ExtendWith(PluginNameServer::class)` を付けたテストクラスは、すべてこの 1 台のサーバーを共有する。
 * プレイヤーは OP の Alice の 1 人。
 */
class PluginNameServer : GameServerExtension() {
    // コマンドを実行するプレイヤー。権限で失敗しないよう OP にする
    val alice by player("Alice", op = true)

    /**
     * 起動するサーバーの種類
     *
     * CI は -Pfukurou.minecraftVersion / -Pfukurou.paperChannel でバージョンとチャンネルを渡す。
     * 省略時は [DEFAULT_VERSION] を、alpha ビルドまで含めて使う。
     */
    override fun type(config: FukurouConfig): ServerType =
        Paper.fromProperties(config, defaultVersion = DEFAULT_VERSION, defaultChannel = PaperChannel.Alpha)

    override fun ServerSpec.configure() {
        // result の id は paper-<version>-pluginname になる
        label = "pluginname"
        plugins {
            // gameTest タスクが shadowJar の成果物のパスを fukurou.plugin.pluginname に渡す
            underTest(PluginSource.systemProperty("pluginname"))
        }
        // ブロックは使わないので、リセットはプレイヤーの状態だけにする
        isolation = Isolation.Reset(arena = null)
    }

    companion object {
        /** -Pfukurou.minecraftVersion を省略したときの Minecraft のバージョン (paper-plugin.yml の apiVersion 以降) */
        const val DEFAULT_VERSION = "26.3"
    }
}
