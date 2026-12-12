/*
 * Written in 2026 by Nikomaru <nikomaru@nikomaru.dev>
 *
 * To the extent possible under law, the author(s) have dedicated all copyright and related and neighboring rights to this software to the public domain worldwide.This software is distributed without any warranty.
 *
 * You should have received a copy of the CC0 Public Domain Dedication along with this software.
 * If not, see <http://creativecommons.org/publicdomain/zero/1.0/>.
 */

package party.morino.pluginname.paper.gametest

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

/**
 * `/pluginname` を実際のクライアントから実行して確かめる
 *
 * メソッド名がそのまま fukurou のテスト id になる。
 */
@ExtendWith(PluginNameServer::class)
class ExampleCommandTest {
    /**
     * `/pluginname` を実行すると、チャットに挨拶が表示されることを確かめる
     *
     * Minecraft 26.4 では Bukkit のコマンドマップ経由で登録されるため、両方の登録方法をこのテストで確認する。
     */
    @Test
    @DisplayName("/pluginname replies with a greeting")
    suspend fun hello(env: PluginNameServer) {
        val mark = env.alice.mark()

        // チャットに入力して送り、サーバーがコマンドを受け取るまで待つ
        env.alice.sendCommand("pluginname")

        // クライアントのログに挨拶のチャットが出るまで待つ
        env.alice.awaitChat(Regex("Hello from PluginName!"), after = mark)
        // チャットが消える前に画面を残す
        env.alice.screenshot("hello")
    }
}
