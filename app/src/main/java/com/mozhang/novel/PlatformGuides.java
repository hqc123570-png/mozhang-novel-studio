package com.mozhang.novel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 六大主流小说平台的简化上架/签约流程与投稿资料包生成逻辑。
 * 流程依据各平台官方帮助中心/作家专区公开信息整理（核对时间：2026 年 12 月），
 * 平台政策会调整，App 内明确提示以官方作者后台最新要求为准。
 */
public final class PlatformGuides {
    public static final String VERIFIED = "2026 年 12 月";

    public static class Step {
        public final String title;
        public final String detail;

        public Step(String title, String detail) {
            this.title = title;
            this.detail = detail;
        }
    }

    public static class PlatformGuide {
        public String key, name, badge, tagline, modelLabel, fitFor, positioning;
        public int accent;
        public String officialUrl, officialLabel, synopsisHint, tagHint, openingHint;
        public List<Step> steps = new ArrayList<>();
        public List<String> materials = new ArrayList<>();
        public List<String> tips = new ArrayList<>();
        public List<String> sources = new ArrayList<>();
    }

    public static class SubmissionPackage {
        public PlatformGuide guide;
        public String positioning;
        public String synopsis;
        public List<String> tags = new ArrayList<>();
        public List<String> checklist = new ArrayList<>();
        public String extraAdvice;
    }

    private static List<PlatformGuide> GUIDES;

    public static synchronized List<PlatformGuide> all() {
        if (GUIDES != null) return GUIDES;
        List<PlatformGuide> list = new ArrayList<>();

        // ---------------- 番茄小说 ----------------
        PlatformGuide g = base("fanqie", "番茄小说", "番", 0xFFE8582E,
                "免费阅读 · 算法推荐 · 新人友好", "免费阅读 / 算法分发",
                "都市脑洞、悬疑、言情、成长、快节奏强钩子",
                "以「强钩子 + 快节奏 + 清晰情绪回报」为核心，开篇尽快抛出异常与倒计时；简介要把反转和情感落点说清楚，适合算法冷启动。",
                "https://fanqienovel.com/", "番茄小说网 · 作家专区",
                "建议 150–350 字：前 2–3 句抛出主角与异常，中段写冲突升级，结尾给情绪钩子；不要写导流信息。",
                "选 3–5 个平台分类/主题标签 + 2–3 个风格标签，如“都市奇幻、悬疑、成长、反转”。",
                "首次签约评估门槛为作品字数满 2 万字；后续评估机会与字数门槛以作家后台最新规则为准。");
        g.steps.add(new Step("注册作者账号", "电脑打开 fanqienovel.com → 作家专区注册；也可下载「番茄作家助手」App，用手机号登录并完善笔名、头像。"));
        g.steps.add(new Step("创建新书", "进入作品管理 →「创建新书」，填写书名、分类、简介并上传封面（无封面可用平台默认模板）。创建后先等待作品信息审核。"));
        g.steps.add(new Step("发布章节", "创建章节，粘贴章节标题与正文并检查审核状态；可存草稿或设置定时发表。章节标题建议使用“第X章 标题”，长度按后台提示控制。"));
        g.steps.add(new Step("补足字数并实名", "持续稳定更新至 2 万字以上，在番茄作家助手完成实名认证，并核对手机号、身份证与银行卡信息一致。"));
        g.steps.add(new Step("申请签约与冷启", "达到字数后在后台申请签约，一般 2–5 个工作日评估，留意站内信；签约后保持更新，达到 10 万字并满足推荐要求后进入算法推荐。"));
        g.materials.addAll(Arrays.asList("书名（规范、无特殊符号）与分类", "作品简介（不写导流信息）", "封面（可用默认模板）", "章节标题与正文（首签门槛 2 万字）", "实名信息（本人手机号、身份证、银行卡）", "大纲图（内投或自荐时作辅助材料，直发通常无需上传）"));
        g.tips.addAll(Arrays.asList("未签约作品默认不对外展示，签约后才产生稿费与站内推荐。", "不要一稿多投；封面不得带外站 logo 或水印。", "后续签约评估机会与字数门槛可能调整，以作家后台显示为准。", "使用 AI 辅助创作时，请遵守平台关于 AI 内容的声明与审核要求，发布前充分人工润色与校对。"));
        g.sources.addAll(Arrays.asList("番茄小说网帮助中心《作品运作说明》https://fanqienovel.com/docs/8231/90699", "番茄小说网帮助中心《作者创作指南》https://fanqienovel.com/docs/8231/90559", "番茄小说公告《从发书到收稿费，需要经历什么》https://notice.fanqienovel.com/docs/9476/zuopinfazhan"));
        list.add(g);

        // ---------------- 起点中文网 ----------------
        g = base("qidian", "起点中文网", "起", 0xFFB23A2B,
                "付费订阅 · 长线成长 · IP 孵化", "付费订阅 / 编辑审读",
                "男频/女频长篇，玄幻、都市、悬疑、轻小说、历史等",
                "以「可持续的长线主线 + 清晰成长/升级路径 + 稳定更新」为核心，重视开篇留存与编辑审读；简介 20–500 字，写到故事卖点与主线承诺。",
                "https://write.qq.com/", "阅文作家专区 · 起点",
                "平台要求 20–500 字；建议 180–350 字，前两句交代主角、世界与核心矛盾，中段写独特设定，结尾留主线期待。",
                "按频道选择“作品类型”，再补充 2–4 个题材/风格标签；不确定时选更贴近内容的主分类。",
                "标准小说新书正文首章需满 1000 字进入审核；正文满 6000 字进入编辑交叉审读，可被提签；自主申请签约通常需起点/昆仑 10 万字（以后台为准）。");
        g.steps.add(new Step("注册并成为作家", "访问起点中文网或阅文作家专区 write.qq.com，注册/登录账号，完成作家注册与实名信息。"));
        g.steps.add(new Step("创建作品", "作家专区 → 作品管理 →「创建作品」，选择频道/目标读者、作品类型与站点，填写书名、简介（20–500 字）并上传封面。"));
        g.steps.add(new Step("上传正文", "在正文分卷「写新章节」上传首章及后续内容；首章需满 1000 字才进入新书审核，审核通过后约 30 分钟可被读者看到。"));
        g.steps.add(new Step("等待审读或申请签约", "正文满 6000 字进入编辑交叉审读，适合的作品会被提签；自主申请签约通常需起点/昆仑 10 万字、QQ阅读等 5 万字，且自主申请机会有限。"));
        g.steps.add(new Step("电子签与上架", "收到站内签约邀请后，按链接完成实名认证、阅读合同并电子签署，审核约 1–2 个工作日；之后保持稳定更新，按编辑安排申请入V。"));
        g.materials.addAll(Arrays.asList("书名、频道/类型、标签、20–500 字简介", "封面（可用默认，建议自制）", "正文分卷章节（首章≥1000 字，6000 字进入交叉审读）", "大纲图与人物设定（内投/与编辑沟通时使用）", "身份证、银行卡等签约资料"));
        g.tips.addAll(Arrays.asList("首章直接进入故事，不用序章、楔子或设定说明充数；章节发在正文分卷。", "不要一稿多投或投给多位编辑；书名、简介中不要堆砌无关热词。", "签约后才产生稿费收益；直发后保持稳定更新比频繁修改章节更重要。", "AI 辅助内容须符合阅文平台规则，投稿前请人工重写与校对，避免模板化表达。"));
        g.sources.addAll(Arrays.asList("阅文作家专区帮助中心 https://write.qq.com/about/help_center.html", "阅文帮助中心《新建作品问题》https://help.yuewen.com/helpcenter/pc/writerMenu?siteId=2"));
        list.add(g);

        // ---------------- 七猫中文网 ----------------
        g = base("qimao", "七猫中文网", "七", 0xFFF08A24,
                "免费阅读 · 强冲突 · 保底扶持", "免费阅读 / 签约评估",
                "都市、言情、悬疑、脑洞、短故事等强情节题材",
                "以「主角目标明确 + 冲突直接 + 情绪浓度高」为核心；七猫站与纵横站门槛不同，直投前先确认站点，简介突出主角、冲突与反转。",
                "https://zuozhe.qimao.com/", "七猫原创作家专区",
                "建议 150–300 字：第一句写主角与困境，第二段写核心冲突和代价，结尾写悬念或情绪钩子。",
                "按“目标读者 → 作品类型 → 作品标签”顺序选择，标签贴紧主线，不要堆无关热词。",
                "七猫站点直投需发布 2 万字正文后可申请签约；纵横站 1 万字系统自动申请（以后台为准）。邮箱内投需开篇 1 万字正文 + 完整大纲。");
        g.steps.add(new Step("实名注册", "进入七猫作家中心/作家助手，使用本人手机号注册并完成实名认证，确保手机号、身份证与银行卡预留手机号一致。"));
        g.steps.add(new Step("创建作品", "填写作品名（建议不超过 20 字）、目标读者（男/女频）、作品类型、标签、主角名、推荐语与简介，创建作品。"));
        g.steps.add(new Step("上传正文", "在作家中心「作品管理 → 写新章节」发布正文。七猫站直投需发布 2 万字；纵横站 1 万字由系统自动申请；短故事为 4000–7 万字。"));
        g.steps.add(new Step("申请签约或邮箱内投", "达到字数后在作品旁点击「申请签约」；也可按官方公布的编辑联系方式邮箱内投，准备开篇 1 万字正文 + 完整大纲 + 简介标签。"));
        g.steps.add(new Step("评估与电子签", "在作者后台查看签约评估与站内信；通过后按指引完成线上电子合同。未签约作品不进入前台展示，签约后才进入新书安全审核与分发。"));
        g.materials.addAll(Arrays.asList("作品名（≤20 字）、目标读者、类型、标签", "主角名 2–3 个、推荐语、作品简介", "开篇正文（七猫站直投 2 万字；邮箱内投 1 万字）", "完整大纲图/大纲文档（邮箱内投建议必附）", "实名信息与收款信息"));
        g.tips.addAll(Arrays.asList("七猫站与纵横站的字数门槛不同，提交前看清站点。", "未签约前不展示，未通过一般不影响转投其他平台，但不要同时一稿多投。", "大纲图在邮箱内投时尤其有用，建议导出 1080×1440 PNG 随正文一起发送。", "AI 辅助创作需按平台规则声明并人工打磨，避免出现大面积模板化段落。"));
        g.sources.addAll(Arrays.asList("七猫原创作家专区帮助中心 https://zuozhe.qimao.com/front/help-center", "七猫中文网《新手作者快速入门攻略指南》https://www.qimao.com/gonggao/62208650921d7d382c75de46/"));
        list.add(g);

        // ---------------- 晋江文学城 ----------------
        g = base("jjwxc", "晋江文学城", "晋", 0xFF3B8C6E,
                "女频向 · 人设与关系 · 文案为王", "女频 / 情感与关系",
                "言情、纯爱、无CP、衍生等；重视人物关系、文案梗与阅读提示",
                "以「鲜明人设 + 关系张力 + 一句话核心梗」为核心。晋江读者先看文案与标签，再决定是否点入；建议文案直接写清主角、CP/关系、核心梗与阅读提示。",
                "https://www.jjwxc.net/", "晋江文学城 · 作者专区",
                "建议 180–350 字：用 2–3 段写清主角设定、关系拉扯与故事钩子，必要时加“阅读提示/排雷”。",
                "内容标签决定频道归属，选 3–5 个准确标签；类型与标签共同决定作品进入哪个频道。",
                "单篇文章满 1 万字且属性等信息完整后，可在电脑网页端「我的晋江 → 写作 → 我要签约」申请，编辑约 7–10 个工作日回复。");
        g.steps.add(new Step("注册并成为作者", "注册晋江读者账号并绑定手机/邮箱，登录后在「读书 → 我要成为作者」申请作者并设置笔名（注册两周内未发文，笔名可能被删除）。"));
        g.steps.add(new Step("补全作者资料", "成为作者后重新登录，在「我的晋江 → 基本信息」补全资料，方便编辑与读者了解你。"));
        g.steps.add(new Step("发表新文与文案", "进入「写作 → 发表新文」，填写作品名、文章类型、内容标签、一句话简介与文案。类型+标签决定所属频道；文案和标签直接影响点入率。"));
        g.steps.add(new Step("上传章节", "在「写作 → 更新旧文/添加章节」上传正文。文章框架和章节发布后不能删除，发布前务必确认书名、类型与文案。"));
        g.steps.add(new Step("电脑端申请签约", "单篇文章满 1 万字且文章属性等信息完整后，在电脑网页端「我的晋江 → 写作 → 我要签约」提交申请，编辑一般 7–10 个工作日回复；手机端暂不支持申请签约。"));
        g.materials.addAll(Arrays.asList("笔名与作者资料", "作品名、文章类型、内容标签、一句话简介、文案", "章节正文（建议先备 1–3 万字）", "封面（自制需确保素材版权，可用默认）", "大纲图与人物设定（申请签约/与编辑沟通时使用）"));
        g.tips.addAll(Arrays.asList("晋江偏女频与人物关系，文案要写清主角、CP/关系、核心梗与阅读提示，避免只有一句文艺口号。", "文章与章节发布后不能删除，发文前请认真校对书名、类型和文案。", "签约年限分 5/10/15/20 年，申请前想清楚；具体以站内协议为准。", "AI 辅助创作请遵守平台规则并进行充分人工改写，避免同质化表达。"));
        g.sources.addAll(Arrays.asList("晋江帮助中心《如何成为作者并发表新文》https://help.jjwxc.net/index.php?c_id=270", "晋江帮助中心《如何成为签约作者》https://help.jjwxc.net/index.php?c_id=224"));
        list.add(g);

        // ---------------- 知乎盐言故事 ----------------
        g = base("zhihu", "知乎盐言故事", "盐", 0xFF2F6FE4,
                "高概念 · 强反转 · 短篇与中长篇", "盐选会员 / 编辑签约",
                "脑洞、悬疑、言情、现实、古风等强设定与强反转故事",
                "以「一句话高概念 + 开篇强钩子 + 连续反转」为核心；标题要立刻传达类型与悬念，投稿时把大纲、人物和试读正文整理成一份可读性强的文档。",
                "https://www.zhihu.com/", "知乎创作中心 / 盐言故事 App",
                "建议 150–280 字，像故事梗概一样写清“谁、遇到什么、反转是什么、结局指向哪里”，不要写成抒情散文。",
                "选 2–4 个题材/情绪标签，如“悬疑、反转、都市、治愈”，贴合征稿活动标签更佳。",
                "短篇通常提交梗概 + 完整正文；中长篇一般提交完整大纲/梗概 + 3 万字以上试读（以后台最新要求为准），建议电脑端投稿。");
        g.steps.add(new Step("注册与实名认证", "使用知乎账号登录并完成实名认证；可在知乎 App「创作中心 → 收益变现 → 盐选合作」或「盐言故事」App「我的 → 成为作者」申请入驻。"));
        g.steps.add(new Step("开通作者权限", "按页面提示填写笔名、创作方向与联系方式，开通盐选作者/盐言故事作者权限。"));
        g.steps.add(new Step("创建作品", "在作者平台点击「创建作品」，选择故事类与短篇/中篇/长篇篇幅，填写标题、标签、简介，上传或在线创作正文。"));
        g.steps.add(new Step("提交投稿材料", "短篇通常提交内容梗概 + 完整正文；中长篇一般提交完整大纲/梗概 + 3 万字以上试读。首次投稿建议用电脑端，便于上传 Word 文档与标记付费卡点。"));
        g.steps.add(new Step("查看反馈与签约", "在作者后台/站内信查看审核与编辑反馈；按邀约完成签约与上架。关注官方征稿活动可获得额外流量与激励。"));
        g.materials.addAll(Arrays.asList("标题、标签、简介", "短篇：内容梗概 + 完整正文", "中长篇：完整大纲/梗概 + 3 万字以上试读（以后台为准）", "大纲图与人物设定（可并入投稿文档）", "实名信息与收款资料"));
        g.tips.addAll(Arrays.asList("盐言故事重高概念、强钩子与反转，标题和开篇要迅速让读者知道“这个故事有什么不一样”。", "具体字数、试读与签约门槛会随活动与后台调整，投稿前以作者平台页面为准。", "不要搬运或一稿多投；短篇在知乎问题下发开篇引流时，注意选择虚构创作声明。", "AI 辅助内容需按平台规则声明并完成人工润色。"));
        g.sources.addAll(Arrays.asList("知乎官方账号盐选作者平台征稿说明（2026）https://m.weibo.cn/detail/5280688032187946", "知乎盐言故事 App 作者入口（以后台实际页面为准）"));
        list.add(g);

        // ---------------- 豆瓣阅读 ----------------
        g = base("douban", "豆瓣阅读", "豆", 0xFF3F7D3B,
                "文学质感 · 完整故事 · 单部签约", "自出版 / 编辑签约",
                "悬疑、女性、幻想、文艺、历史，重视完整故事与文字质感",
                "以「完整故事 + 独特文本气质 + 清晰类型定位」为核心；简介建议写清起因、人物关系、关键推动因素与结局走向，用“为什么这样发展”留住读者。",
                "https://read.douban.com/submit/", "豆瓣阅读 · 作者中心",
                "建议 250–450 字，写清来龙去脉与故事魅力，不要只写半截悬念；标签最多 8 个，自定标签最多 2 个。",
                "先选频道/类型与平台预设标签，再补充 1–2 个自定标签；不要把角色名、自造词、自夸词当标签。",
                "单部连载或中篇字数满 2 万字后可在作者中心申请签约，责编也可能主动邀请；审核一般约 10 个工作日。");
        g.steps.add(new Step("注册作者", "用豆瓣账号登录豆瓣阅读；App「我的 → 作者中心 → 成为作者」，或电脑访问 read.douban.com/submit 注册作者。"));
        g.steps.add(new Step("创建作品", "在作者中心创建连载或中篇，填写频道/类型、书名、标签、作品简介与导言，上传章节并设置章节标题层级。"));
        g.steps.add(new Step("发布与优化包装", "作品提交后自动上线；完善标签、简介与排版，便于读者和编辑发现。标签最多 8 个，自定标签最多 2 个。"));
        g.steps.add(new Step("申请签约", "单部连载或中篇字数满 2 万字后，在作者中心申请签约；也可能收到责编邀请。审核一般约 10 个工作日，在作者中心用户消息中查看结果。"));
        g.steps.add(new Step("签约与定价", "签约后由责编对接修改与运营，可按规则申请入V或完结后整本定价；同人作品暂不支持签约，原则上不接受未成年作者签约。"));
        g.materials.addAll(Arrays.asList("豆瓣账号与作者资料", "书名、频道/类型、标签（最多 8 个）、简介/导言", "排版后的章节（满 2 万字可申请签约）", "大纲图与人物设定（申请签约时补充给责编）", "签约所需身份与收款信息"));
        g.tips.addAll(Arrays.asList("豆瓣阅读更看重完整故事与文字质感，简介建议写清故事来龙去脉，而不是只留省略号。", "标签决定榜单与推荐位，不要把角色名、自造专有名词或评价性文字当标签。", "签约只针对单部作品，不绑定作者其他作品；分成与授权范围以合同为准。", "AI 辅助内容需符合平台规范并经过充分人工打磨，避免套路化表达。"));
        g.sources.addAll(Arrays.asList("豆瓣阅读帮助中心《申请签约》《签约作品福利及说明》（以 read.douban.com 作者中心为准）", "豆瓣阅读《原创小说写作指南》"));
        list.add(g);

        GUIDES = list;
        return GUIDES;
    }

    private static PlatformGuide base(String key, String name, String badge, int accent, String tagline,
                                      String modelLabel, String fitFor, String positioning, String url,
                                      String officialLabel, String synopsisHint, String tagHint, String openingHint) {
        PlatformGuide g = new PlatformGuide();
        g.key = key;
        g.name = name;
        g.badge = badge;
        g.accent = accent;
        g.tagline = tagline;
        g.modelLabel = modelLabel;
        g.fitFor = fitFor;
        g.positioning = positioning;
        g.officialUrl = url;
        g.officialLabel = officialLabel;
        g.synopsisHint = synopsisHint;
        g.tagHint = tagHint;
        g.openingHint = openingHint;
        return g;
    }

    public static PlatformGuide find(String key) {
        for (PlatformGuide g : all()) if (g.key.equals(key)) return g;
        return all().get(0);
    }

    public static SubmissionPackage buildPackage(NovelProject p, PlatformGuide g) {
        SubmissionPackage sp = new SubmissionPackage();
        sp.guide = g;
        sp.positioning = p.title + "｜" + g.name + "投稿定位：" + g.positioning;
        sp.synopsis = synopsisFor(p, g);
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        for (String t : p.tags) {
            if (tags.size() < 6) tags.add(t);
        }
        if ("qimao".equals(g.key)) {
            tags.add("强冲突");
        } else if ("jjwxc".equals(g.key)) {
            tags.add("人物关系");
            tags.add("成长");
        } else if ("zhihu".equals(g.key)) {
            tags.add("高概念");
            tags.add("反转");
        } else if ("douban".equals(g.key)) {
            tags.add("文学质感");
        } else if ("qidian".equals(g.key)) {
            tags.add("长线成长");
        } else if ("fanqie".equals(g.key)) {
            tags.add("快节奏");
        }
        sp.tags = new ArrayList<>(tags);
        if (sp.tags.size() > 8) sp.tags = sp.tags.subList(0, 8);

        sp.extraAdvice = adviceFor(p, g);
        sp.checklist.add("作品名：《" + p.title + "》（提交前在目标平台搜索是否重名）");
        sp.checklist.add("作品类型：" + p.genre + "（以后台可选项为准，可按平台频道微调）");
        sp.checklist.add("目标读者：" + p.audience);
        sp.checklist.add("作品简介：已按平台口径整理，约 " + NovelProject.countChineseWords(sp.synopsis) + " 字（" + g.synopsisHint.split("：")[0] + "）");
        sp.checklist.add("作品标签：" + joinTags(sp.tags) + "（" + g.tagHint + "）");
        sp.checklist.add("正文试读：当前 " + p.chapters.size() + " 章 / 约 " + p.getWordCount() + " 字；" + g.openingHint);
        sp.checklist.add("大纲图片：在「大纲图」页生成并导出 PNG；直发通常不上传，邮箱内投/编辑沟通时作为附件很有用");
        sp.checklist.add("合规检查：确认无侵权、无违规内容；使用 AI 辅助创作时按平台要求声明，并完成人工润色与校对");
        return sp;
    }

    private static String joinTags(List<String> tags) {
        StringBuilder sb = new StringBuilder();
        for (String t : tags) {
            if (sb.length() > 0) sb.append(" / ");
            sb.append(t);
        }
        return sb.toString();
    }

    private static String synopsisFor(NovelProject p, PlatformGuide g) {
        String full = p.synopsis == null ? "" : p.synopsis.trim();
        String log = p.logline == null ? "" : p.logline.trim();
        int max;
        switch (g.key) {
            case "fanqie":
                max = 340;
                break;
            case "qidian":
                max = 420;
                break;
            case "qimao":
                max = 300;
                break;
            case "jjwxc":
                max = 360;
                break;
            case "zhihu":
                max = 280;
                break;
            default:
                max = 460;
                break;
        }
        if ("zhihu".equals(g.key)) {
            return cut(full.replace("\n", ""), max);
        }
        if ("jjwxc".equals(g.key)) {
            String s = (log.isEmpty() ? "" : "「" + log + "」\n\n") + full;
            return cut(s, max + 60);
        }
        if ("douban".equals(g.key)) {
            return cut(full, max);
        }
        return cut(full, max);
    }

    private static String cut(String s, int max) {
        if (s == null) return "";
        s = s.trim();
        if (s.length() <= max) return s;
        String sub = s.substring(0, max);
        int idx = Math.max(sub.lastIndexOf('。'), Math.max(sub.lastIndexOf('！'), sub.lastIndexOf('？')));
        if (idx >= max * 0.6) return sub.substring(0, idx + 1);
        return sub + "……";
    }

    private static String adviceFor(NovelProject p, PlatformGuide g) {
        switch (g.key) {
            case "fanqie":
                return "开篇建议：把“" + p.logline + "”压缩成 80 字以内的导语放在简介最前面，前三章至少完成一次小反转；保持日更，签约前把 2 万字存稿备齐。";
            case "qidian":
                return "开篇建议：第一章直接进入主角的困境与独特设定，不要用大段世界观说明；内投/编辑沟通时附上「正文 Word + 写作思路 Word + 大纲图 PNG」三件套。";
            case "qimao":
                return "开篇建议：第一段就写清主角要什么、谁在拦、失败会失去什么；邮箱内投时邮件标题可写“作品名+类型+字数+目标站点”，附件放开篇正文、大纲图与简介。";
            case "jjwxc":
                return "开篇建议：文案第一行写清人设与关系张力，再补 3–5 个内容标签；如果投言情频道，可在简介末尾加“阅读提示/排雷”，减少读者预期错位。";
            case "zhihu":
                return "开篇建议：标题可尝试“设定 + 反常结果”的高概念句式；开篇 300 字内进入异常，先给钩子再补背景，中长篇记得准备完整大纲图和 3 万字以上试读。";
            default:
                return "开篇建议：保留文字的克制与画面感，简介写清来龙去脉；投稿前统一章节层级与标点，附上大纲图，方便责编快速判断作品气质。";
        }
    }
}