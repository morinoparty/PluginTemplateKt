import { MarkdownCopyButton, ViewOptionsPopover } from "fumadocs-ui/layouts/docs/page";

import { gitConfig, llmsFullPath } from "@/lib/shared";

// AI に渡す URL はサイトの外から開けるよう、オリジンを含める
// リンクはメニューを開いたときにブラウザで描画されるため、オリジンのないプリレンダー時は省略してよい
const llmsFullUrl =
    typeof window === "undefined"
        ? undefined
        : new URL(`${import.meta.env.BASE_URL}${llmsFullPath.slice(1)}`, window.location.origin).href;

/** ドキュメントの全文をコピーするボタンと、全文を AI サービスに渡して質問するメニュー */
export function PageActions({ path }: { path: string }) {
    return (
        <div className="not-prose flex flex-row flex-wrap items-center gap-2 border-b pb-6">
            <MarkdownCopyButton markdownUrl={llmsFullPath} />
            <ViewOptionsPopover
                markdownUrl={llmsFullPath}
                pageUrl={llmsFullUrl}
                githubUrl={`https://github.com/${gitConfig.user}/${gitConfig.repo}/blob/${gitConfig.branch}/docs/content/docs/${path}`}
            />
        </div>
    );
}
