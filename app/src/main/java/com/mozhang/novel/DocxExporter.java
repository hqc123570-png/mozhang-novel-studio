package com.mozhang.novel;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 纯 Java 的 .docx 导出器（WordprocessingML）。
 * 不依赖第三方库，直接在手机上生成可编辑的 Word 文档：
 *  - 小说正文（封面 + 动态目录 + 分章正文）
 *  - 写作思路（封面 + 动态目录 + 各创作维度 + 分章大纲）
 *  - 指定平台的上架资料包
 */
public final class DocxExporter {
    private static final String W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String R_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";

    private DocxExporter() {
    }

    public static byte[] novelDocx(NovelProject p) {
        Doc d = new Doc("《" + p.title + "》小说正文");
        d.cover("《" + p.title + "》", "小说正文",
                new String[]{
                        "作品类型：" + p.genre,
                        "目标读者：" + p.audience,
                        "章节字数：" + p.chapters.size() + " 章 · 约 " + p.getWordCount() + " 字",
                        "创作引擎：" + p.getEngineLabel() + " · " + NovelProject.nowIso()
                }, p.logline,
                "本文档由墨章 · AI 小说工坊生成，正文为创作草稿，发布前请人工润色、校对并遵守平台规范。");
        d.toc("目录");
        d.sectionBreak();
        for (int i = 0; i < p.chapters.size(); i++) {
            NovelProject.Chapter c = p.chapters.get(i);
            d.heading1(c.title, i > 0);
            d.body(c.content);
        }
        d.center("— 全文完 —", true);
        d.finish();
        return d.bytes();
    }

    public static byte[] writingPlanDocx(NovelProject p) {
        Doc d = new Doc("《" + p.title + "》写作思路");
        d.cover("《" + p.title + "》", "写作思路",
                new String[]{
                        "核心命题：" + p.genre + " · 人物 · 结构 · 伏笔 · 节奏",
                        "目标读者：" + p.audience,
                        "作品体量：" + p.chapters.size() + " 章 · 每章约 " + p.wordsPerChapter + " 字",
                        "创作引擎：" + p.getEngineLabel() + " · " + NovelProject.nowIso()
                }, p.logline,
                "写作思路与小说正文分开成册，便于改稿、投稿与编辑沟通。本文档为 AI 辅助生成的创作草稿，请结合个人表达人工打磨。");
        d.toc("目录");
        d.sectionBreak();
        for (NovelProject.PlanSection s : p.writingPlan) {
            d.heading1(s.heading, false);
            d.body(s.content);
        }
        d.heading1("附录：分章大纲速览", false);
        for (int i = 0; i < p.outline.size(); i++) {
            NovelProject.ChapterOutline o = p.outline.get(i);
            d.noIndentBold(o.title);
            d.body("核心事件：" + o.summary + (o.purpose.isEmpty() ? "" : "\n叙事作用：" + o.purpose)
                    + (o.hook.isEmpty() ? "" : "\n章末钩子：" + o.hook));
        }
        d.center("— 写作思路完 —", true);
        d.finish();
        return d.bytes();
    }

    public static byte[] submissionPackageDocx(NovelProject p, PlatformGuides.PlatformGuide g, PlatformGuides.SubmissionPackage sp) {
        Doc d = new Doc("《" + p.title + "》" + g.name + "上架资料包");
        d.cover("《" + p.title + "》", g.name + " · 上架资料包",
                new String[]{
                        "作品类型：" + p.genre + "｜目标读者：" + p.audience,
                        "作品体量：" + p.chapters.size() + " 章 · 约 " + p.getWordCount() + " 字",
                        "流程核对：" + PlatformGuides.VERIFIED + "（以官方作者后台为准）",
                        "生成工具：墨章 · AI 小说工坊"
                }, p.logline,
                "本资料包用于整理投稿文案与检查材料，不代表平台官方模板；提交前请按作者后台最新页面核对字数门槛与字段要求。");
        d.toc("目录");
        d.sectionBreak();

        d.heading1("一、投稿定位", false);
        d.body(sp.positioning);

        d.heading1("二、作品信息卡", false);
        d.body("作品名：《" + p.title + "》\n作品类型：" + p.genre + "\n目标读者：" + p.audience
                + "\n一句话卖点：" + p.logline + "\n作品标签：" + join(sp.tags, " / "));

        d.heading1("三、作品简介（" + g.name + "版）", false);
        d.body(sp.synopsis);
        d.small("平台口径提示：" + g.synopsisHint);

        d.heading1("四、作品标签", false);
        d.body(join(sp.tags, " / "));
        d.small("标签提示：" + g.tagHint);

        d.heading1("五、上架 / 签约简化流程（" + g.name + "）", false);
        for (int i = 0; i < g.steps.size(); i++) {
            PlatformGuides.Step s = g.steps.get(i);
            d.heading2("步骤 " + (i + 1) + "：" + s.title, false);
            d.body(s.detail);
        }
        d.small("流程核对时间：" + PlatformGuides.VERIFIED + "。平台政策会调整，请以官方作者后台最新要求为准。官方入口：" + g.officialUrl);

        d.heading1("六、材料准备清单", false);
        for (String s : sp.checklist) d.bullet(s);

        d.heading1("七、避坑提示与投稿建议", false);
        for (String s : g.tips) d.bullet(s);
        d.body("给本作品的额外建议：" + sp.extraAdvice);

        d.heading1("八、分章大纲速览", false);
        for (int i = 0; i < p.outline.size(); i++) {
            NovelProject.ChapterOutline o = p.outline.get(i);
            d.noIndentBold(o.title);
            d.body(o.summary + (o.hook.isEmpty() ? "" : "\n章末钩子：" + o.hook));
        }

        d.heading1("九、流程来源与说明", false);
        d.body("本资料包中的流程为简化整理，便于作者快速了解主要步骤，不构成平台官方规则。主要参考" + g.name + "公开帮助中心/作家专区信息（核对时间：" + PlatformGuides.VERIFIED + "）：");
        for (String s : g.sources) d.bullet(s);
        d.small("同时提醒：使用 AI 辅助创作时，请遵守目标平台关于 AI 内容的声明、审核与原创性要求，并完成人工润色、事实核对与版权自查。");
        d.center("— 上架资料包完 —", true);
        d.finish();
        return d.bytes();
    }

    private static String join(List<String> list, String sep) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            if (sb.length() > 0) sb.append(sep);
            sb.append(s);
        }
        return sb.toString();
    }

    // =====================================================================
    // Minimal WordprocessingML builder
    // =====================================================================

    private static class Doc {
        private final String title;
        private final StringBuilder body = new StringBuilder();

        Doc(String title) {
            this.title = title;
        }

        void cover(String mainTitle, String subtitle, String[] meta, String quote, String footnote) {
            p("Title", null, mainTitle);
            p("Subtitle", null, subtitle);
            p("Meta", null, String.join("\n", meta));
            p("Quote", null, quote == null || quote.trim().isEmpty() ? "" : quote);
            p("Small", null, footnote);
            body.append(pageBreak());
        }

        void toc(String heading) {
            p("TocHeading", null, heading);
            body.append("<w:p><w:pPr><w:pStyle w:val=\"TOC\"/></w:pPr>")
                    .append("<w:r><w:fldChar w:fldCharType=\"begin\" w:dirty=\"true\"/></w:r>")
                    .append("<w:r><w:instrText xml:space=\"preserve\"> TOC \\o \"1-2\" \\h \\z \\u </w:instrText></w:r>")
                    .append("<w:r><w:fldChar w:fldCharType=\"separate\"/></w:r>")
                    .append("<w:r><w:t>打开 Word 后如未显示目录，请右键此处选择“更新域”。</w:t></w:r>")
                    .append("<w:r><w:fldChar w:fldCharType=\"end\"/></w:r></w:p>");
        }

        void heading1(String text, boolean pageBreakBefore) {
            String pPr = "<w:pPr><w:pStyle w:val=\"Heading1\"/>" + (pageBreakBefore ? "<w:pageBreakBefore/>" : "") + "</w:pPr>";
            body.append("<w:p>").append(pPr).append(run(text, null, null, null)).append("</w:p>");
        }

        void heading2(String text, boolean pageBreakBefore) {
            String pPr = "<w:pPr><w:pStyle w:val=\"Heading2\"/>" + (pageBreakBefore ? "<w:pageBreakBefore/>" : "") + "</w:pPr>";
            body.append("<w:p>").append(pPr).append(run(text, null, null, null)).append("</w:p>");
        }

        void body(String text) {
            if (text == null) return;
            String[] parts = text.split("\\n");
            for (String part : parts) {
                if (part.trim().isEmpty()) continue;
                p("Body", null, part.trim());
            }
        }

        void noIndentBold(String text) {
            p("BodyNoIndent", null, text, true);
        }

        void bullet(String text) {
            p("Bullet", null, text);
        }

        void small(String text) {
            p("SmallLeft", null, text);
        }

        void center(String text, boolean noIndent) {
            p(noIndent ? "CenterNoIndent" : "Center", null, text);
        }

        private void p(String style, String align, String text) {
            p(style, align, text, false);
        }

        private void p(String style, String align, String text, boolean bold) {
            StringBuilder sb = new StringBuilder();
            sb.append("<w:p><w:pPr><w:pStyle w:val=\"").append(style).append("\"/>");
            if (align != null) sb.append("<w:jc w:val=\"").append(align).append("\"/>");
            sb.append("</w:pPr>");
            if (text != null && !text.isEmpty()) sb.append(run(text, bold ? Boolean.TRUE : null, null, null));
            sb.append("</w:p>");
            body.append(sb);
        }

        private String run(String text, Boolean bold, String color, Integer szHalf) {
            StringBuilder sb = new StringBuilder();
            sb.append("<w:r>");
            if (bold != null || color != null || szHalf != null) {
                sb.append("<w:rPr>");
                if (bold != null && bold) sb.append("<w:b/><w:bCs/>");
                if (color != null) sb.append("<w:color w:val=\"").append(color).append("\"/>");
                if (szHalf != null) sb.append("<w:sz w:val=\"").append(szHalf).append("\"/><w:szCs w:val=\"").append(szHalf).append("\"/>");
                sb.append("</w:rPr>");
            }
            String[] lines = text.split("\\n", -1);
            for (int i = 0; i < lines.length; i++) {
                if (i > 0) sb.append("<w:br/>");
                sb.append("<w:t xml:space=\"preserve\">").append(xml(lines[i])).append("</w:t>");
            }
            sb.append("</w:r>");
            return sb.toString();
        }

        private static String pageBreak() {
            return "<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>";
        }

        void sectionBreak() {
            String sect = "<w:p><w:pPr><w:sectPr>"
                    + "<w:pgSz w:w=\"11906\" w:h=\"16838\"/>"
                    + "<w:pgMar w:top=\"1417\" w:right=\"1417\" w:bottom=\"1417\" w:left=\"1417\" w:header=\"720\" w:footer=\"720\" w:gutter=\"0\"/>"
                    + "<w:cols w:space=\"425\"/><w:docGrid w:type=\"lines\" w:linePitch=\"312\"/>"
                    + "</w:sectPr></w:pPr></w:p>";
            body.append(sect);
        }

        void finish() {
            // 最后一节带页码页脚，从 1 开始编号
            body.append("<w:sectPr>")
                    .append("<w:footerReference w:type=\"default\" r:id=\"rId2\"/>")
                    .append("<w:pgSz w:w=\"11906\" w:h=\"16838\"/>")
                    .append("<w:pgMar w:top=\"1417\" w:right=\"1417\" w:bottom=\"1417\" w:left=\"1417\" w:header=\"720\" w:footer=\"720\" w:gutter=\"0\"/>")
                    .append("<w:cols w:space=\"425\"/><w:docGrid w:type=\"lines\" w:linePitch=\"312\"/>")
                    .append("<w:pgNumType w:start=\"1\"/>")
                    .append("</w:sectPr>");
        }

        byte[] bytes() {
            try {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8);
                entry(zos, "[Content_Types].xml", contentTypes());
                entry(zos, "_rels/.rels", rootRels());
                entry(zos, "docProps/core.xml", coreXml(title));
                entry(zos, "docProps/app.xml", appXml());
                entry(zos, "word/document.xml", documentXml());
                entry(zos, "word/styles.xml", stylesXml());
                entry(zos, "word/settings.xml", settingsXml());
                entry(zos, "word/numbering.xml", numberingXml());
                entry(zos, "word/footer1.xml", footerXml());
                entry(zos, "word/_rels/document.xml.rels", documentRels());
                zos.finish();
                return baos.toByteArray();
            } catch (Exception e) {
                throw new RuntimeException("生成 Word 文档失败：" + e.getMessage(), e);
            }
        }

        private String documentXml() {
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<w:document xmlns:w=\"" + W_NS + "\" xmlns:r=\"" + R_NS + "\" xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\">"
                    + "<w:body>" + body + "</w:body></w:document>";
        }

        private static void entry(ZipOutputStream zos, String name, String content) throws Exception {
            zos.putNextEntry(new ZipEntry(name));
            zos.write(content.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }

        private static String contentTypes() {
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                    + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
                    + "<Override PartName=\"/word/settings.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml\"/>"
                    + "<Override PartName=\"/word/numbering.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml\"/>"
                    + "<Override PartName=\"/word/footer1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml\"/>"
                    + "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>"
                    + "<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>"
                    + "</Types>";
        }

        private static String rootRels() {
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>"
                    + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
                    + "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties\" Target=\"docProps/app.xml\"/>"
                    + "</Relationships>";
        }

        private static String documentRels() {
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                    + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer\" Target=\"footer1.xml\"/>"
                    + "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/settings\" Target=\"settings.xml\"/>"
                    + "<Relationship Id=\"rId4\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering\" Target=\"numbering.xml\"/>"
                    + "</Relationships>";
        }

        private static String coreXml(String title) {
            String now = DateTimeFormatter.ISO_INSTANT.format(Instant.now());
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" "
                    + "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:dcterms=\"http://purl.org/dc/terms/\" "
                    + "xmlns:dcmitype=\"http://purl.org/dc/dcmitype/\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">"
                    + "<dc:title>" + xml(title) + "</dc:title>"
                    + "<dc:creator>墨章 · AI 小说工坊</dc:creator>"
                    + "<cp:lastModifiedBy>墨章 · AI 小说工坊</cp:lastModifiedBy>"
                    + "<dcterms:created xsi:type=\"dcterms:W3CDTF\">" + now + "</dcterms:created>"
                    + "<dcterms:modified xsi:type=\"dcterms:W3CDTF\">" + now + "</dcterms:modified>"
                    + "</cp:coreProperties>";
        }

        private static String appXml() {
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\" "
                    + "xmlns:vt=\"http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes\">"
                    + "<Application>Mozhang Novel Studio</Application><DocSecurity>0</DocSecurity><ScaleCrop>false</ScaleCrop>"
                    + "<Company></Company><LinksUpToDate>false</LinksUpToDate><SharedDoc>false</SharedDoc>"
                    + "<HyperlinksChanged>false</HyperlinksChanged><AppVersion>16.0000</AppVersion></Properties>";
        }

        private static String footerXml() {
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<w:ftr xmlns:w=\"" + W_NS + "\"><w:p><w:pPr><w:pStyle w:val=\"Footer\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:r><w:fldChar w:fldCharType=\"begin\"/></w:r>"
                    + "<w:r><w:instrText xml:space=\"preserve\"> PAGE </w:instrText></w:r>"
                    + "<w:r><w:fldChar w:fldCharType=\"separate\"/></w:r>"
                    + "<w:r><w:t>1</w:t></w:r>"
                    + "<w:r><w:fldChar w:fldCharType=\"end\"/></w:r></w:p></w:ftr>";
        }

        private static String settingsXml() {
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<w:settings xmlns:w=\"" + W_NS + "\">"
                    + "<w:zoom w:percent=\"100\"/><w:defaultTabStop w:val=\"420\"/>"
                    + "<w:updateFields w:val=\"true\"/>"
                    + "<w:compat><w:compatSetting w:name=\"compatibilityMode\" w:uri=\"http://schemas.microsoft.com/office/word\" w:val=\"15\"/></w:compat>"
                    + "</w:settings>";
        }

        private static String numberingXml() {
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<w:numbering xmlns:w=\"" + W_NS + "\">"
                    + "<w:abstractNum w:abstractNumId=\"0\"><w:multiLevelType w:val=\"singleLevel\"/>"
                    + "<w:lvl w:ilvl=\"0\"><w:start w:val=\"1\"/><w:numFmt w:val=\"bullet\"/><w:lvlText w:val=\"•\"/><w:lvlJc w:val=\"left\"/>"
                    + "<w:pPr><w:ind w:left=\"420\" w:hanging=\"240\"/></w:pPr>"
                    + "<w:rPr><w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\" w:eastAsia=\"宋体\"/></w:rPr></w:lvl>"
                    + "</w:abstractNum><w:num w:numId=\"1\"><w:abstractNumId w:val=\"0\"/></w:num></w:numbering>";
        }

        private static String stylesXml() {
            String rFontsSong = "<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"宋体\" w:cs=\"Times New Roman\"/>";
            String rFontsHei = "<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"黑体\" w:cs=\"Times New Roman\"/>";
            String rFontsKai = "<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:eastAsia=\"楷体\" w:cs=\"Times New Roman\"/>";
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<w:styles xmlns:w=\"" + W_NS + "\">"
                    + "<w:docDefaults><w:rPrDefault><w:rPr>" + rFontsSong + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/><w:lang w:val=\"en-US\" w:eastAsia=\"zh-CN\"/></w:rPr></w:rPrDefault>"
                    + "<w:pPrDefault><w:pPr><w:spacing w:after=\"0\" w:line=\"360\" w:lineRule=\"auto\"/></w:pPr></w:pPrDefault></w:docDefaults>"

                    + "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/><w:qFormat/>"
                    + "<w:pPr><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"360\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"200\" w:firstLine=\"480\"/><w:jc w:val=\"both\"/></w:pPr>"
                    + "<w:rPr>" + rFontsSong + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/><w:color w:val=\"000000\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Title\"><w:name w:val=\"Title\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"Subtitle\"/><w:qFormat/>"
                    + "<w:pPr><w:spacing w:before=\"0\" w:after=\"360\" w:line=\"320\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:rPr>" + rFontsHei + "<w:b/><w:bCs/><w:sz w:val=\"36\"/><w:szCs w:val=\"36\"/><w:color w:val=\"000000\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Subtitle\"><w:name w:val=\"Subtitle\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"Body\"/><w:qFormat/>"
                    + "<w:pPr><w:spacing w:before=\"0\" w:after=\"240\" w:line=\"300\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:rPr>" + rFontsKai + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/><w:color w:val=\"000000\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"Body\"/><w:qFormat/>"
                    + "<w:pPr><w:keepNext/><w:keepLines/><w:spacing w:before=\"280\" w:after=\"120\" w:line=\"320\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"left\"/><w:outlineLvl w:val=\"0\"/></w:pPr>"
                    + "<w:rPr>" + rFontsHei + "<w:b/><w:bCs/><w:sz w:val=\"32\"/><w:szCs w:val=\"32\"/><w:color w:val=\"000000\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Heading2\"><w:name w:val=\"heading 2\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"Body\"/><w:qFormat/>"
                    + "<w:pPr><w:keepNext/><w:keepLines/><w:spacing w:before=\"220\" w:after=\"100\" w:line=\"300\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"left\"/><w:outlineLvl w:val=\"1\"/></w:pPr>"
                    + "<w:rPr>" + rFontsHei + "<w:b/><w:bCs/><w:sz w:val=\"28\"/><w:szCs w:val=\"28\"/><w:color w:val=\"000000\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"TocHeading\"><w:name w:val=\"TOC Heading\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"TOC\"/><w:qFormat/>"
                    + "<w:pPr><w:spacing w:before=\"0\" w:after=\"240\" w:line=\"320\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:rPr>" + rFontsHei + "<w:b/><w:bCs/><w:sz w:val=\"32\"/><w:szCs w:val=\"32\"/><w:color w:val=\"000000\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"TOC\"><w:name w:val=\"toc 1\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"TOC\"/>"
                    + "<w:pPr><w:spacing w:before=\"0\" w:after=\"60\" w:line=\"240\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"left\"/></w:pPr>"
                    + "<w:rPr>" + rFontsSong + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Body\"><w:name w:val=\"Body Text\"/><w:basedOn w:val=\"Normal\"/><w:qFormat/>"
                    + "<w:pPr><w:spacing w:before=\"0\" w:after=\"80\" w:line=\"360\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"200\" w:firstLine=\"480\"/><w:jc w:val=\"both\"/></w:pPr>"
                    + "<w:rPr>" + rFontsSong + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"BodyNoIndent\"><w:name w:val=\"Body No Indent\"/><w:basedOn w:val=\"Body\"/>"
                    + "<w:pPr><w:spacing w:before=\"120\" w:after=\"40\" w:line=\"320\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"left\"/><w:keepNext/></w:pPr>"
                    + "<w:rPr>" + rFontsHei + "<w:b/><w:bCs/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Bullet\"><w:name w:val=\"List Paragraph\"/><w:basedOn w:val=\"Normal\"/>"
                    + "<w:pPr><w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"1\"/></w:numPr><w:spacing w:before=\"0\" w:after=\"60\" w:line=\"340\" w:lineRule=\"auto\"/><w:ind w:left=\"420\" w:hanging=\"240\" w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"left\"/></w:pPr>"
                    + "<w:rPr>" + rFontsSong + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Quote\"><w:name w:val=\"Quote\"/><w:basedOn w:val=\"Normal\"/><w:qFormat/>"
                    + "<w:pPr><w:spacing w:before=\"120\" w:after=\"240\" w:line=\"340\" w:lineRule=\"auto\"/><w:ind w:left=\"600\" w:right=\"600\" w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:rPr>" + rFontsKai + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/><w:color w:val=\"333333\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Meta\"><w:name w:val=\"Meta\"/><w:basedOn w:val=\"Normal\"/>"
                    + "<w:pPr><w:spacing w:before=\"80\" w:after=\"80\" w:line=\"320\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:rPr>" + rFontsSong + "<w:sz w:val=\"21\"/><w:szCs w:val=\"21\"/><w:color w:val=\"404040\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Small\"><w:name w:val=\"Small Centered\"/><w:basedOn w:val=\"Normal\"/>"
                    + "<w:pPr><w:spacing w:before=\"200\" w:after=\"0\" w:line=\"300\" w:lineRule=\"auto\"/><w:ind w:left=\"480\" w:right=\"480\" w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:rPr>" + rFontsSong + "<w:sz w:val=\"18\"/><w:szCs w:val=\"18\"/><w:color w:val=\"666666\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"SmallLeft\"><w:name w:val=\"Small Left\"/><w:basedOn w:val=\"Normal\"/>"
                    + "<w:pPr><w:spacing w:before=\"60\" w:after=\"80\" w:line=\"300\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"left\"/></w:pPr>"
                    + "<w:rPr>" + rFontsSong + "<w:sz w:val=\"21\"/><w:szCs w:val=\"21\"/><w:color w:val=\"595959\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Center\"><w:name w:val=\"Centered\"/><w:basedOn w:val=\"Normal\"/>"
                    + "<w:pPr><w:spacing w:before=\"240\" w:after=\"80\" w:line=\"320\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:rPr>" + rFontsHei + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"CenterNoIndent\"><w:name w:val=\"Centered No Indent\"/><w:basedOn w:val=\"Center\"/>"
                    + "<w:pPr><w:spacing w:before=\"360\" w:after=\"80\" w:line=\"320\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:rPr>" + rFontsHei + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr></w:style>"

                    + "<w:style w:type=\"paragraph\" w:styleId=\"Footer\"><w:name w:val=\"footer\"/><w:basedOn w:val=\"Normal\"/>"
                    + "<w:pPr><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/><w:ind w:firstLineChars=\"0\" w:firstLine=\"0\"/><w:jc w:val=\"center\"/></w:pPr>"
                    + "<w:rPr>" + rFontsSong + "<w:sz w:val=\"18\"/><w:szCs w:val=\"18\"/><w:color w:val=\"595959\"/></w:rPr></w:style>"
                    + "</w:styles>";
        }
    }

    private static String xml(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&apos;"); break;
                default:
                    if (c == 0x0B || c == 0x0C || (c < 0x20 && c != '\t' && c != '\n' && c != '\r')) {
                        // 忽略 XML 不允许的控制字符
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}