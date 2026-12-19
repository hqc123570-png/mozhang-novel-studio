package com.mozhang.novel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 离线灵感引擎：不联网即可完整生成简介、标签、分章大纲、正文与写作思路。
 * 内置《雾港来信》精修示例，其他设定按六种题材的世界观与节拍模板生成，适合快速起草与演示。
 * 类中不依赖 Android API，可在普通 JVM 中直接运行测试。
 */
public class LocalEngine {

    public void generate(NovelProject seed, GeneratorCallback cb) {
        try {
            cb.onProgress(6, "解析设定", "正在提取标题、题材与目标读者");
            sleep(180);
            NovelProject p = initProject(seed);

            if (shouldUseSample(p)) {
                p = SampleNovel.build(p);
                cb.onProgress(24, "搭建大纲", "示例故事：6 章倒计时结构，已生成分章大纲");
                sleep(220);
                cb.onProgress(38, "设计人物与写作思路", "已整理人物弧光、伏笔与节奏");
                sleep(220);
                for (int i = 0; i < p.chapters.size(); i++) {
                    int pct = 48 + (i + 1) * 40 / p.chapters.size();
                    cb.onProgress(pct, "撰写正文", "第 " + (i + 1) + " 章 " + stripChapterNo(p.chapters.get(i).title) + " 已完成");
                    sleep(260);
                }
                cb.onProgress(94, "提炼简介与标签", "已生成作品简介、一句话卖点与 8 个标签");
                sleep(180);
                cb.onProgress(100, "整理投稿资料", "正文、写作思路、大纲图与平台投稿包均已就绪");
                sleep(160);
                cb.onSuccess(p);
                return;
            }

            cb.onProgress(16, "搭建大纲", "正在按题材节拍拆分 " + p.chapterCount + " 章大纲");
            sleep(180);
            StoryBible b = buildBible(p);
            fillOutlineAndPlan(p, b);

            cb.onProgress(34, "设计人物与写作思路", "已建立主角、同伴、核心规则与叙事节奏");
            sleep(180);

            Random rnd = new Random(p.id.hashCode() ^ p.title.hashCode());
            for (int i = 0; i < p.outline.size(); i++) {
                int pct = 40 + (i + 1) * 48 / Math.max(1, p.outline.size());
                cb.onProgress(pct, "撰写正文", "正在写第 " + (i + 1) + " 章：" + stripChapterNo(p.outline.get(i).title));
                sleep(90);
                String body = buildChapterBody(i, p.chapterCount, p.outline.get(i), p.wordsPerChapter, b, rnd);
                NovelProject.Chapter ch = new NovelProject.Chapter();
                ch.index = i + 1;
                ch.title = p.outline.get(i).title;
                ch.content = body;
                p.chapters.add(ch);
            }

            cb.onProgress(94, "提炼简介与标签", "已生成作品简介、一句话卖点与平台标签");
            sleep(150);
            cb.onProgress(100, "整理投稿资料", "正文、写作思路、大纲图与平台投稿包均已就绪");
            sleep(120);
            cb.onSuccess(p);
        } catch (Exception e) {
            cb.onError("离线生成失败：" + (e.getMessage() == null ? "未知错误" : e.getMessage()), false);
        }
    }

    /** 同步生成，供桌面测试与示例导出使用。 */
    public NovelProject generateSync(NovelProject seed) {
        NovelProject p = initProject(seed);
        if (shouldUseSample(p)) return SampleNovel.build(p);
        StoryBible b = buildBible(p);
        fillOutlineAndPlan(p, b);
        Random rnd = new Random(p.id.hashCode() ^ p.title.hashCode());
        for (int i = 0; i < p.outline.size(); i++) {
            NovelProject.Chapter ch = new NovelProject.Chapter();
            ch.index = i + 1;
            ch.title = p.outline.get(i).title;
            ch.content = buildChapterBody(i, p.chapterCount, p.outline.get(i), p.wordsPerChapter, b, rnd);
            p.chapters.add(ch);
        }
        return p;
    }

    private NovelProject initProject(NovelProject seed) {
        NovelProject p = new NovelProject();
        p.id = seed.id == null || seed.id.isEmpty() ? NovelProject.newId() : seed.id;
        p.title = seed.title == null ? "" : seed.title.trim();
        p.idea = seed.idea == null ? "" : seed.idea.trim();
        p.audience = seed.audience == null ? "" : seed.audience.trim();
        p.genre = seed.genre == null || seed.genre.isEmpty() ? "都市奇幻" : seed.genre;
        p.chapterCount = seed.chapterCount <= 0 ? 6 : seed.chapterCount;
        p.wordsPerChapter = seed.wordsPerChapter <= 0 ? 1200 : seed.wordsPerChapter;
        p.engine = "offline";
        p.createdAt = System.currentTimeMillis();
        p.updatedAt = p.createdAt;
        return p;
    }

    private boolean shouldUseSample(NovelProject p) {
        return p.chapterCount == 6 && SampleNovel.matches(p.title, p.idea);
    }

    private static String stripChapterNo(String title) {
        if (title == null) return "";
        int idx = title.indexOf(' ');
        return idx >= 0 && idx < 8 ? title.substring(idx + 1) : title;
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---------------------------------------------------------------------
    // 世界设定与题材套件
    // ---------------------------------------------------------------------

    private static class GenreKit {
        String city, place, role, companionRole, force, rule, ruleShort, secret, secretShort;
        String goal, deadline, cost, costShort, theme, motifDefault, weather, sensory;
        String past, pastDetail, clue, objectDetail, wonder, life, inciting, emotional;
        String[] names;
        String[] dialogues;
        String[] titles;
        String[] tags;
    }

    private static class StoryBible {
        String name, companion, motif;
        int days, remainingDays;
        GenreKit k;
    }

    private static Map<String, GenreKit> KITS;

    private static synchronized Map<String, GenreKit> kits() {
        if (KITS != null) return KITS;
        Map<String, GenreKit> m = new LinkedHashMap<>();

        GenreKit k = new GenreKit();
        k.city = "临雾市";
        k.place = "拾光旧物铺";
        k.role = "旧物修复师";
        k.companionRole = "夜间邮差";
        k.force = "一封封被退回的旧信";
        k.rule = "每完成一次告别，送信人就会失去一段与委托有关的记忆";
        k.ruleShort = "每一次送达都要用一段记忆来换";
        k.secret = "这些旧信来自十年前一场无人认领的火灾，所有收件人都曾欠下一句没来得及说的话";
        k.secretShort = "旧信来自十年前那场无人认领的火灾";
        k.goal = "在七天之内把三封旧信送到正确的人手里";
        k.deadline = "第七天夜里";
        k.cost = "一段关于过去的记忆";
        k.costShort = "一段关于过去的记忆";
        k.theme = "告别不是把过去留在原地，而是带着记忆继续生活";
        k.motifDefault = "那封旧信";
        k.weather = "薄雾";
        k.sensory = "潮气混着旧纸和木头的味道，从门缝里慢慢渗进来";
        k.past = "小时候在铺子后院晒书的下午";
        k.pastDetail = "阳光落在竹席上，师父用鸡毛掸子轻轻敲着书脊，说每件旧物都记得自己被人珍惜过";
        k.clue = "一张被折成小方块的旧车票";
        k.objectDetail = "一只掉了漆的搪瓷杯和半截铅笔";
        k.wonder = "街灯亮起时，{motif}在掌心微微发热，像有什么东西隔着很远的年月轻轻应了一声。";
        k.life = "守着这间生意清淡的小店，把别人的旧物修得看不出裂痕，却很少提起自己的事";
        k.inciting = "一桩迟到了十年的托付找上门，要求她在七天内跑完三段没有送达的告别";
        k.emotional = "普通人在失去与释怀之间的细微变化";
        k.names = new String[]{"林见夏", "沈知遥", "许青禾", "顾南乔", "周予安", "程砚", "陆时屿", "江晚"};
        k.dialogues = new String[]{
                "有些东西不是坏了，是它不肯再替人硬撑。",
                "你听见钟声了吗？这里只有你能听见。",
                "别急着修好它。先看看它想让你记住谁。",
                "规则不是拿来困住人的，是提醒你代价在哪。",
                "你以为自己在找答案，其实是答案在等你。",
                "有些门只开一次，错过了就得等下一个雾天。",
                "别把我当成引路的人，我也在学着不回头。",
                "如果告别一定会疼，你还要不要听那一句话？",
                "真正需要修好的，从来不是那只钟。",
                "天亮之前，我们还有一次选择。"
        };
        k.titles = new String[]{"停在傍晚的钟", "只在雾里出现的信", "第一位来客", "倒着走的时间", "借来的十分钟", "被藏起的地址", "旧物会说话", "守夜人的秘密", "雾散以前", "钟声响起时", "慢信铺开张了", "没有落款的明信片"};
        k.tags = new String[]{"旧物修复", "慢节奏", "反转", "治愈", "群像"};
        m.put("都市奇幻", k);

        k = new GenreKit();
        k.city = "临江市";
        k.place = "老城档案馆";
        k.role = "档案整理员";
        k.companionRole = "独立记者";
        k.force = "一份不断被修改的旧案卷宗";
        k.rule = "每当一条线索被证实，关键证人的证词就会变化一次";
        k.ruleShort = "越接近真相，证词就越不可靠";
        k.secret = "十五年前的失踪案并没有结案，当年的办案记录被人刻意抽走了七页";
        k.secretShort = "十五年前的失踪案从未真正结案";
        k.goal = "在七十二小时内找出失踪的第七页档案";
        k.deadline = "第三天凌晨";
        k.cost = "一段最信任的记忆";
        k.costShort = "一段最信任的记忆";
        k.theme = "真相不是把过去钉死，而是让被沉默的人重新被看见";
        k.motifDefault = "那页失踪的档案";
        k.weather = "冷雨";
        k.sensory = "雨点敲在铁皮窗檐上，旧纸受潮后散发出微酸的气味";
        k.past = "刚入行时跟着老馆长整理旧卷宗的清晨";
        k.pastDetail = "老馆长戴着白手套，一页页抚平卷角，说档案不会替任何人撒谎，只会等一个肯读完它的人";
        k.clue = "一枚夹在封皮夹层里的旧领扣";
        k.objectDetail = "一只停走的机械表和半盒受潮的火柴";
        k.wonder = "窗外有车灯扫过墙面，光影在档案袋上停了一瞬。{name}忽然想起证词里那个没人解释的时间空档。";
        k.life = "每天按编号归档、登记、关灯，把生活过得像一排不会出错的档案盒";
        k.inciting = "一页本该销毁的旧档案出现在她的办公桌上，上面写着她从未见过、却与自己有关的名字";
        k.emotional = "小人物在陈年旧案里的犹疑、勇气与互相托付";
        k.names = new String[]{"苏砚", "陈默", "许知行", "林岚", "沈微", "周凛", "叶澄", "顾川"};
        k.dialogues = new String[]{
                "证词对不上，不是有人说谎，就是有人记错了自己在乎什么。",
                "别碰那页纸，边缘还留着上一双手的痕迹。",
                "消失的不是证据，是有人比我们更早一步。",
                "你相信巧合吗？我不信，尤其是在这里。",
                "每个人都只说了一半真话，剩下的一半才要命。",
                "时间线看着完整，其实中间少了一个人。",
                "越接近答案，越要小心谁最希望你停下来。",
                "旧案不会自己翻页，除非有人重新把它打开。",
                "如果那晚不止一个目击者呢？",
                "天亮以后，这案子就不再是原来的样子了。"
        };
        k.titles = new String[]{"失踪的第七页", "不合口的证词", "凌晨四点的灯", "旧档案里的名字", "第二现场", "被改写的日期", "雨夜来客", "沉默的目击者", "最后一通电话", "缺口", "天亮以后", "没有署名的新案"};
        k.tags = new String[]{"旧案重查", "双线叙事", "社会派", "反转", "烧脑"};
        m.put("悬疑推理", k);

        k = new GenreKit();
        k.city = "上京";
        k.place = "城南绣坊";
        k.role = "年轻绣娘";
        k.companionRole = "背着旧琴的游方画师";
        k.force = "一桩牵连两族的旧婚约";
        k.rule = "每逢月圆，那半枚玉佩会显出上一任主人的记忆";
        k.ruleShort = "每看清一次玉佩，就要承担前人的一段因果";
        k.secret = "十年前的婚约并非背弃，而是两家为保住对方血脉共同演的一场戏";
        k.secretShort = "当年的婚约是一场为保人而演的戏";
        k.goal = "在月圆之前把半枚玉佩送回它真正的主人手里";
        k.deadline = "第七个月圆夜";
        k.cost = "一段最珍视的私心";
        k.costShort = "一段最珍视的私心";
        k.theme = "真正的相守不是替对方决定去留，而是让彼此都有选择";
        k.motifDefault = "那半枚旧玉佩";
        k.weather = "细雨";
        k.sensory = "檐下潮气浸着丝线的微光，巷口飘来桂花与药炉的味道";
        k.past = "及笄那年在上元灯会走失的夜晚";
        k.pastDetail = "满街灯火倒映在河里，有人提着一盏兔子灯从桥那头走来，把惊慌的她带回了家";
        k.clue = "绣绷夹层里的一缕褪色红线";
        k.objectDetail = "一把磨得发亮的铜剪和半盏冷掉的桂花酿";
        k.wonder = "檐角的雨珠落在青石板上，声音很轻。{name}隔着半开的窗看出去，长街尽头有一盏灯正慢慢靠近。";
        k.life = "守着绣坊接些修补旧衣的零活，把日子过得安静而体面";
        k.inciting = "一位不速之客送来半枚玉佩，请她在月圆前绣完一幅缺了落款的旧图";
        k.emotional = "克制情意下的试探、守约与共同担当";
        k.names = new String[]{"沈昭昭", "谢清辞", "顾云舒", "萧景行", "裴砚", "温如许", "宋知意", "陆怀瑾"};
        k.dialogues = new String[]{
                "这世上的事，躲得过旁人的眼，躲不过自己的心。",
                "你既来了，便别急着走。雨停之前，听我说完。",
                "一纸婚书能绑住两家，却绑不住一个人愿不愿意回头。",
                "旁人只看见我掌中的灯，看不见灯下等的人。",
                "这枚玉佩缺了半块，倒像在等另一个半块回来。",
                "宫里的话要反着听，只有雪落下来的时候是真的。",
                "你若信我，便把这一步交给我。",
                "旧约不是绳索，是有人替后来的人留了一盏灯。",
                "明日城门一开，很多事就由不得我们了。",
                "我不求岁岁荣华，只求长街尽头有人等我。"
        };
        k.titles = new String[]{"春灯初上", "旧玉佩", "雨夜同舟", "一纸婚书", "宫墙柳色", "故人来信", "灯会生变", "半枚同心结", "城门外", "长街雪落", "岁岁长安", "故人归"};
        k.tags = new String[]{"久别重逢", "双强", "微悬疑", "体面人谈恋爱", "HE"};
        m.put("古代言情", k);

        k = new GenreKit();
        k.city = "穹顶七号城";
        k.place = "地下种子库";
        k.role = "生态工程师";
        k.companionRole = "黑市记忆修复师";
        k.force = "一份正在倒计时的静默协议";
        k.rule = "每次回溯星图，都会消耗一段个人记忆作为燃料";
        k.ruleShort = "每次回溯都要用一段私人记忆来换";
        k.secret = "种子库里的零号样本不是植物，而是上一座城市留下的生态主脑";
        k.secretShort = "零号样本是上一座城市留下的生态主脑";
        k.goal = "在穹顶断电前重启零号样本并找到真正的种子坐标";
        k.deadline = "第五次断电";
        k.cost = "一段关于家人的记忆";
        k.costShort = "一段关于家人的记忆";
        k.theme = "活下去不是把资源攥紧，而是为后来的人留下可以生长的东西";
        k.motifDefault = "那枚星图芯片";
        k.weather = "循环风";
        k.sensory = "空气过滤系统发出低沉的嗡鸣，金属地板泛着一层冷白的光";
        k.past = "灾难前在旧阳台上看星星的夜晚";
        k.pastDetail = "父亲把一颗种子放在她掌心，说只要还有人愿意种东西，世界就还没到尽头";
        k.clue = "一枚刻着旧城编号的空白种子盒";
        k.objectDetail = "一盏电量只剩两格的应急灯和半瓶循环水";
        k.wonder = "穹顶的警示灯由蓝转白，空气循环系统发出低低的嗡鸣。控制台上的倒计时又跳了一格。";
        k.life = "每天校准温湿度、记录发芽率，把每粒种子的死活都写进表格";
        k.inciting = "种子库的零号样本忽然失踪，主控台只留下一枚星图芯片和五天倒计时";
        k.emotional = "末日秩序里仍然不肯熄灭的信任与希望";
        k.names = new String[]{"林岚", "沈星遥", "陆原", "许昼", "程野", "苏零", "江澈", "叶航"};
        k.dialogues = new String[]{
                "警报不是故障，是系统在提醒我们还有多少时间。",
                "种子库的记录少了一页，权限却来自最高层。",
                "别相信穹顶外的读数，先相信你的眼睛。",
                "每一次回溯都要付出代价，这次也一样。",
                "协议写得很清楚：先保证更多的人活下去。",
                "如果你在星图里看见自己的名字，立刻关掉它。",
                "地下城没有真正的早晨，但我们还是得起床。",
                "零号样本不是解药，它更像一个还没问出口的问题。",
                "倒计时还剩七小时，我们只能带走一样东西。",
                "新世界不会自己到来，得有人先把门打开。"
        };
        k.titles = new String[]{"第七码头的警报", "失效的种子", "穹顶之下", "静默协议", "星图偏差", "地下城来客", "零号样本", "最后一次补给", "倒计时", "重启", "新世界的第一缕光", "更远处的信号"};
        k.tags = new String[]{"末世", "团队", "解谜", "硬设定", "希望感"};
        m.put("科幻末日", k);

        k = new GenreKit();
        k.city = "青禾镇";
        k.place = "老街照相馆";
        k.role = "返乡摄影师";
        k.companionRole = "留在镇上开修车铺的老同学";
        k.force = "一封迟到十年的同学会邀请";
        k.rule = "每整理出一张旧照片，就会想起一个被自己忽略的人";
        k.ruleShort = "每翻出一段旧事，都要重新面对一次当时的选择";
        k.secret = "父亲当年关掉照相馆并非失败，而是为了凑钱供她去省城读书";
        k.secretShort = "照相馆的关门藏着父亲没说出口的支持";
        k.goal = "在父亲生日前修复完一整墙旧底片并重新开一次影展";
        k.deadline = "第十天傍晚";
        k.cost = "一次证明自己没错的机会";
        k.costShort = "一次证明自己没错的机会";
        k.theme = "成长不是走得多远，而是终于能理解当初留下的人";
        k.motifDefault = "那本旧相册";
        k.weather = "晚霞";
        k.sensory = "街口飘来炒栗子的甜香，旧相纸在灯下泛着柔和的黄";
        k.past = "高中毕业那年在照相馆门口拍合影的傍晚";
        k.pastDetail = "父亲把快门线塞进她手里，说去吧，站到中间，今天你才是主角";
        k.clue = "暗房药水柜后面的一叠汇款单";
        k.objectDetail = "一台掉漆的海鸥相机和半盒受潮的相纸";
        k.wonder = "巷口传来收摊的动静，谁家的电视正播着熟悉的片头曲。{name}站在门口，忽然觉得这座小镇并没有自己想的那样远。";
        k.life = "在省城接商业拍摄、修图、赶稿，把日程排得很满，三年没怎么回家";
        k.inciting = "她为了卖掉老街铺面回到青禾镇，却在暗房里发现一整墙从未冲洗的底片";
        k.emotional = "普通家庭的误解、体谅与重新靠近";
        k.names = new String[]{"陈禾", "林小满", "周远", "许青", "顾念", "沈桥", "宋阳", "叶宁"};
        k.dialogues = new String[]{
                "回来并不丢人，丢人的是明明想回来，却一直嘴硬。",
                "照片会褪色，可你当时为什么按下快门，不该忘。",
                "这间店撑到今天，不是因为运气，是有人没舍得放手。",
                "有些话当面说不出口，写下来也算数。",
                "你以为自己错过的是机会，其实只是绕了一段路。",
                "同学会上人人都说挺好，只有你知道谁没来。",
                "我妈的账本上记着每一笔开销，却从没记过自己。",
                "雨停了就出去走走吧，老街没有你想的那么窄。",
                "重开这扇门不难，难的是别再拿过去罚自己。",
                "去更远的地方看看，回来的时候，你会认得路。"
        };
        k.titles = new String[]{"回到青禾镇", "旧相册", "街角的店", "没有寄出的照片", "一场误会", "母亲的账本", "雨停之后", "同学来电", "重新开店", "合影", "春天来了", "更远的地方"};
        k.tags = new String[]{"返乡", "亲情", "治愈", "小城群像", "现实向"};
        m.put("现实成长", k);

        k = new GenreKit();
        k.city = "青岚山";
        k.place = "听雨剑庐";
        k.role = "外门弟子";
        k.companionRole = "背着药箱的游方医修";
        k.force = "一道正在裂开的古老封印";
        k.rule = "每柄古剑认主，都要以持剑人的一段执念为代价";
        k.ruleShort = "每借一次剑意，就要放下一段执念";
        k.secret = "残剑并非凶兵，而是初代宗主为封住山底灵脉留下的最后一道锁";
        k.secretShort = "残剑是初代宗主留下的最后一道封印";
        k.goal = "在灵脉暴走前找回残剑缺失的剑心并重铸封印";
        k.deadline = "第七夜子时";
        k.cost = "一段支撑自己走到今天的执念";
        k.costShort = "一段支撑自己走到今天的执念";
        k.theme = "真正的强大不是斩断一切，而是知道为何拔剑、为谁收剑";
        k.motifDefault = "那柄无名残剑";
        k.weather = "山雨";
        k.sensory = "松针上的雨水滴在青石上，空气里浮着微冷的灵草气息";
        k.past = "刚入山门时在听雨庐扫阶的清晨";
        k.pastDetail = "师父坐在廊下擦剑，说剑尖朝外容易，难的是知道什么时候把剑收回鞘里";
        k.clue = "半枚刻着古篆的断铁";
        k.objectDetail = "一只缺口的粗瓷碗和一柄没有剑穗的长剑";
        k.wonder = "远处山雾翻涌，灵气像细小的光尘从林间升起。{name}按住腰间的剑柄，听见心底有极轻的一声剑鸣。";
        k.life = "每天扫阶、挑水、练最基础的引气诀，是外门最不起眼的弟子";
        k.inciting = "一柄没有名字的残剑在雨夜落入剑庐，剑身映出七日后灵脉崩裂的景象";
        k.emotional = "少年人在责任、执念与同伴之间的成长";
        k.names = new String[]{"沈惊鸿", "谢无妄", "顾长风", "叶清玄", "陆昭", "苏问雪", "江逐月", "林栖"};
        k.dialogues = new String[]{
                "剑无名，人却不能不记得自己为何拔剑。",
                "山门外的雨洗不净旧尘，只洗得亮新痕。",
                "灵脉异动不是吉兆，是有人在深处敲响了门。",
                "你握的不是剑柄，是上一任主人没放下的执念。",
                "藏经阁里的书不会骗人，写书的人会。",
                "破境之前先问心，心若不稳，灵力越盛越危险。",
                "禁地不是不能进，是进去的人得自己找路回来。",
                "故人之约拖得越久，欠下的因果越重。",
                "宗门大比只分高下，不分对错，可你要分。",
                "最后一剑不必华丽，能护住身后的人就够了。"
        };
        k.titles = new String[]{"山门外的雨", "无名残剑", "外门试炼", "灵脉异动", "夜访藏经阁", "剑鸣", "禁地裂缝", "故人之约", "破境", "宗门大比", "最后一剑", "云开见月"};
        k.tags = new String[]{"剑修", "群像", "热血", "反转", "成长流"};
        m.put("玄幻修仙", k);

        KITS = m;
        return KITS;
    }

    private static GenreKit kitFor(String genre) {
        GenreKit k = kits().get(genre);
        return k != null ? k : kits().get("都市奇幻");
    }

    private static final Map<String, String> MOTIFS = new LinkedHashMap<>();

    static {
        MOTIFS.put("船票", "那张旧船票");
        MOTIFS.put("明信片", "那张没有落款的明信片");
        MOTIFS.put("怀表", "那只倒着走的怀表");
        MOTIFS.put("座钟", "那座停摆的旧座钟");
        MOTIFS.put("钟表", "那座停摆的旧钟");
        MOTIFS.put("日记", "那本缺页的旧日记");
        MOTIFS.put("相册", "那本旧相册");
        MOTIFS.put("照片", "那张泛黄的旧照片");
        MOTIFS.put("信件", "那封旧信");
        MOTIFS.put("书信", "那封旧信");
        MOTIFS.put("信", "那封旧信");
        MOTIFS.put("书", "那本旧书");
        MOTIFS.put("唱片", "那张旧唱片");
        MOTIFS.put("胶片", "那卷未冲洗的胶片");
        MOTIFS.put("钥匙", "那把旧钥匙");
        MOTIFS.put("地图", "那张旧地图");
        MOTIFS.put("玉佩", "那半枚旧玉佩");
        MOTIFS.put("剑", "那柄旧剑");
        MOTIFS.put("玉佩", "那半枚旧玉佩");
        MOTIFS.put("芯片", "那枚旧芯片");
        MOTIFS.put("种子", "那粒旧种子");
        MOTIFS.put("邮票", "那枚旧邮票");
        MOTIFS.put("木箱", "那只旧木箱");
        MOTIFS.put("灯塔", "那座旧灯塔");
        MOTIFS.put("便利店", "那家旧便利店");
        MOTIFS.put("书店", "那家旧书店");
    }

    private static String extractName(String idea, GenreKit kit, Random rnd) {
        String[] patterns = {
                "(?:主角|主人公|女主|男主)[：:，,\\s]*([\\u4e00-\\u9fa5]{2,4})",
                "(?:名叫|叫做|叫)([\\u4e00-\\u9fa5]{2,3})"
        };
        for (String pat : patterns) {
            Matcher m = Pattern.compile(pat).matcher(idea);
            if (m.find()) {
                String s = m.group(1);
                if (s.length() >= 2) return s;
            }
        }
        return kit.names[Math.abs(rnd.nextInt()) % kit.names.length];
    }

    private static String pickCompanion(String idea, String name, GenreKit kit, Random rnd) {
        Matcher m = Pattern.compile("(?:伙伴|同伴|搭档|男主|女主)[：:，,\\s]*([\\u4e00-\\u9fa5]{2,4})").matcher(idea);
        if (m.find()) return m.group(1);
        for (int i = 0; i < 8; i++) {
            String c = kit.names[Math.abs(rnd.nextInt()) % kit.names.length];
            if (!c.equals(name)) return c;
        }
        return "程野";
    }

    private static String extractMotif(String idea, GenreKit kit) {
        String best = null;
        int bestPos = Integer.MAX_VALUE;
        for (Map.Entry<String, String> e : MOTIFS.entrySet()) {
            int pos = idea.indexOf(e.getKey());
            if (pos >= 0 && pos < bestPos) {
                bestPos = pos;
                best = e.getValue();
            }
        }
        return best != null ? best : kit.motifDefault;
    }

    private StoryBible buildBible(NovelProject p) {
        GenreKit k = kitFor(p.genre);
        Random rnd = new Random(p.id.hashCode() * 31L + p.title.hashCode());
        StoryBible b = new StoryBible();
        b.k = k;
        b.name = extractName(p.idea, k, rnd);
        b.companion = pickCompanion(p.idea, b.name, k, rnd);
        b.motif = extractMotif(p.idea, k);
        boolean seven = p.genre.equals("都市奇幻") || p.genre.equals("古代言情") || p.genre.equals("玄幻修仙");
        b.days = p.genre.equals("悬疑推理") ? 3 : (p.genre.equals("科幻末日") ? 5 : (seven ? 7 : 10));
        b.remainingDays = b.days;
        return b;
    }

    private String token(String s, StoryBible b) {
        if (s == null) return "";
        GenreKit k = b.k;
        return s.replace("{name}", b.name)
                .replace("{companion}", b.companion)
                .replace("{crole}", k.companionRole)
                .replace("{motif}", b.motif)
                .replace("{city}", k.city)
                .replace("{place}", k.place)
                .replace("{role}", k.role)
                .replace("{force}", k.force)
                .replace("{rule}", k.rule)
                .replace("{ruleShort}", k.ruleShort)
                .replace("{secret}", k.secret)
                .replace("{secretShort}", k.secretShort)
                .replace("{goal}", k.goal)
                .replace("{deadline}", k.deadline)
                .replace("{days}", String.valueOf(b.days))
                .replace("{cost}", k.cost)
                .replace("{costShort}", k.costShort)
                .replace("{theme}", k.theme)
                .replace("{weather}", k.weather)
                .replace("{sensory}", k.sensory)
                .replace("{past}", k.past)
                .replace("{pastDetail}", k.pastDetail)
                .replace("{clue}", k.clue)
                .replace("{objectDetail}", k.objectDetail)
                .replace("{wonder}", k.wonder)
                .replace("{life}", k.life)
                .replace("{inciting}", k.inciting)
                .replace("{emotional}", k.emotional);
    }

    private int[] beatsFor(int count) {
        if (count <= 6) return new int[]{0, 1, 3, 5, 9, 10};
        if (count <= 10) return new int[]{0, 1, 2, 3, 4, 5, 7, 8, 9, 10};
        return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
    }

    private static final String[] PURPOSES = {
            "建立主角日常与核心缺口，埋下第一条异常线索",
            "抛出倒计时任务与第一段关系，给读者明确的追读目标",
            "用行动初探规则，制造第一次小试探",
            "让核心规则落地，用代价证明故事不是无风险闯关",
            "抬高情感与行动成本，逼主角作出第一次真正选择",
            "中点揭示秘密的一角，改变读者对事件的理解",
            "让旧事回潮，制造伙伴冲突与关系裂缝",
            "揭开同伴的秘密，把外部任务转成内部情感问题",
            "在终局前完成人物准备，把悬念收束到单一选择",
            "高潮集中回收伏笔，用可见行动完成主题表达",
            "展示选择后的新秩序，让主题落回具体生活",
            "打开系列化空间，在温柔余韵中留下新钩子"
    };

    private static final String[] HOOK_LINES = {
            "更深的秘密，已经从缝隙里露出了第一行字。",
            "第一张倒计时牌，在无人察觉时开始走动。",
            "他们以为找到了答案，却只推开了另一扇门。",
            "规则第一次露出代价，没有人能全身而退。",
            "退路消失的同时，真正的选择才刚刚开始。",
            "所有偶然在此刻对上了同一条线。",
            "最亲近的人，藏着最不敢说出口的那部分。",
            "被隐瞒的真相揭开后，信任必须重新建立。",
            "天亮之前，只剩最后一次机会。",
            "最后一枚伏笔落地，故事再也回不到从前。",
            "新的日常，并不等于旧的伤口从未存在。",
            "下一封信已经抵达，收件人仍是最初的那个人。"
    };

    private String summaryFor(int beat, StoryBible b, int chapterNo) {
        String t;
        switch (beat) {
            case 0:
                t = "{name}在{city}以{role}的身份过着普通日子。直到{motif}出现，{place}的秩序被悄悄撕开一道口子。{name}第一次意识到，自己熟悉的{city}，藏着没有被说出的旧事。";
                break;
            case 1:
                t = "一件与{motif}有关的异象把{name}推向{days}天倒计时：{goal}。{companion}以{crole}的身份出现，带来第一条可验证的线索；{name}决定迈出第一步。";
                break;
            case 2:
                t = "{name}与{companion}第一次主动试探规则：他们在{place}找到新的痕迹，却也因此惊动了{force}。线索看似指向答案，实际把二人引向更深的秘密。";
                break;
            case 3:
                t = "规则第一次清晰显形：{rule}。为了验证它，{name}不得不付出一点小小的代价，并发现{companion}与{force}之间早有联系。";
                break;
            case 4:
                t = "第一次真正的代价落在{name}身上：{cost}。与此同时，{force}开始收紧包围，{name}必须在退回去与继续查下去之间作选择。";
                break;
            case 5:
                t = "二人在{place}发现关键证据，{secret}。原本以为的偶然，其实是有人提前安排好的托付；局势由此转向。";
                break;
            case 6:
                t = "旧事重新找上门来。{name}与{companion}因是否继续追查产生分歧，{companion}在争执中暴露出一段一直隐瞒的往事，二人被迫重新建立信任。";
                break;
            case 7:
                t = "{companion}的秘密被彻底揭开：对方一直知道{secretShort}，也一直在等一个能把真相说出口的时机。{name}终于明白，隐瞒不是阻碍，而是另一道尚未完成的托付。";
                break;
            case 8:
                t = "真相近在眼前，代价却比预想更重。在最后的准备中，{name}把选择权交还给自己，并决定在{deadline}到来前完成{goal}。";
                break;
            case 9:
                t = "关键一夜到来。{name}在{place}直面{force}，用属于自己的方式完成最后一次选择：{goal}。此前埋下的伏笔集中回收，局势不可逆转。";
                break;
            case 10:
                t = "风暴过后，{name}回到{place}，重新整理留下的痕迹。所有选择带来了新的日常；有些关系改变了形状，却比从前更牢固。";
                break;
            default:
                t = "看似平静的新日常里，{name}开始承担新的责任。一封新的来信带来下一个悬念，故事在温柔余韵中打开更大的世界。";
                break;
        }
        String s = token(t, b);
        // 去掉“的”字堆叠或空值造成的重复标点
        s = s.replace("。。", "。").replace("，。", "。");
        return s;
    }

    private void fillOutlineAndPlan(NovelProject p, StoryBible b) {
        GenreKit k = b.k;
        p.logline = token("当{role}{name}在{city}遇见{motif}，{goal}；而{ruleShort}。", b);
        p.synopsis = token("{name}是{city}的一名{role}，{life}。直到{motif}出现，{inciting}。\n\n"
                + "{name}与{crole}{companion}循着线索追查，发现{secret}。{rule}。随着{force}步步逼近，{name}必须在{deadline}之前{goal}，并决定自己愿意为答案付出什么。\n\n"
                + "故事围绕“{theme}”展开，在" + p.genre + "的外壳下写出{emotional}。整体节奏明快、章末有钩子，适合" + p.audience + "阅读。", b);
        p.tags.clear();
        p.tags.add(p.genre);
        for (String t : k.tags) p.tags.add(t);
        p.tags.add("成长");

        p.outline.clear();
        int[] beats = beatsFor(p.chapterCount);
        for (int i = 0; i < beats.length && i < k.titles.length; i++) {
            int beat = beats[i];
            NovelProject.ChapterOutline o = new NovelProject.ChapterOutline();
            o.title = "第" + (i + 1) + "章 " + k.titles[beat % k.titles.length];
            o.summary = summaryFor(beat, b, i + 1);
            o.purpose = PURPOSES[beat % PURPOSES.length];
            o.hook = HOOK_LINES[beat % HOOK_LINES.length];
            p.outline.add(o);
        }

        p.writingPlan.clear();
        p.writingPlan.add(new NovelProject.PlanSection("一、核心命题", "“" + k.theme + "”。故事用“" + b.motif + "”作为贯穿物件，把抽象主题落在看得见、摸得着的行动上。"));
        p.writingPlan.add(new NovelProject.PlanSection("二、核心冲突与张力", "外部冲突：{name}必须在{days}天内{goal}，而{force}不断收紧时间与选择。\n内部冲突：{name}习惯用“{role}”的方式处理问题，却必须面对{ruleShort}。任务每推进一步，代价就更具体一分，使“得到答案”与“守住自己”互相拉扯。".replace("{name}", b.name).replace("{days}", String.valueOf(b.days)).replace("{goal}", k.goal).replace("{force}", k.force).replace("{role}", k.role).replace("{ruleShort}", k.ruleShort)));
        p.writingPlan.add(new NovelProject.PlanSection("三、人物弧光与小传", "主角" + b.name + "：身份是" + k.city + "的" + k.role + "，" + k.life + "。起初只想尽快回到原有轨道，却在追查“" + b.motif + "”的过程中学会直面" + k.cost + "，完成从回避到承担的转变。\n同伴" + b.companion + "：身份是" + k.companionRole + "，掌握关键线索，却因隐瞒真相与" + b.name + "产生冲突；最终从替人守密的旁观者变成并肩承担的人。\n对手/压力源：" + k.force + "，既是外部阻碍，也是所有人物不敢面对之事的具象化。"));
        p.writingPlan.add(new NovelProject.PlanSection("四、结构与节奏", "共 " + p.chapterCount + " 章，采用“日常裂缝—异象委托—规则试探—代价升级—真相反转—高潮抉择—余波新生”的节拍。每章承担一个明确功能：前半章推进线索或关系，后半章让规则或代价落地，章末留下一个具体钩子。适合" + p.audience + "连续追读。"));
        p.writingPlan.add(new NovelProject.PlanSection("五、叙事视角与语言风格", "以" + b.name + "为中心的第三人称限知视角，只写主角能感知、会误判的信息，让读者与主角同步接近真相。语言上少用抽象判断，多用“" + k.sensory + "”这类具体感官细节；场景推进以动作和对话为主，情绪落点放在物件与选择上。"));
        p.writingPlan.add(new NovelProject.PlanSection("六、伏笔与回收", "1. 核心物件“" + b.motif + "”：第 1 章作为异常出现，中点揭示它与“" + k.secretShort + "”的联系，高潮成为完成选择的道具。\n2. 规则“" + k.rule + "”：从主角的怀疑、试探到付出代价，严格保持一致，不临时增加无铺垫的新能力。\n3. 同伴的回避：前几章用停顿、转移话题埋线，中段揭开" + b.companion + "的隐瞒，高潮用行动兑现信任。"));
        p.writingPlan.add(new NovelProject.PlanSection("七、爽点、泪点与钩子设计", "爽点：线索连续对榫、规则被验证、主角在压力下主动出招，每章给读者一次“原来如此”的小满足。\n泪点：把主题落在“" + k.theme + "”上，让告别、和解或牺牲发生在具体关系里，而不是喊口号。\n钩子：每章末尾抛出新线索、新代价或新选择，最后一章用“新来信/新来客”打开续作空间。"));
        p.writingPlan.add(new NovelProject.PlanSection("八、续写与系列化方向", "本作可扩展为单元结构：每一封来信/每一位来客对应一个普通人的未完成心愿，主角用同一套规则帮助对方完成告别或选择，同时用一条长线追问“" + k.secretShort + "”背后的更大秘密。后续可新增配角视角番外，补充同伴隐瞒真相期间的选择。"));
        p.writingPlan.add(new NovelProject.PlanSection("九、AI 辅助创作说明", "本文档为墨章·AI 小说工坊离线灵感引擎生成的“写作思路”分册。内容是基于用户设定的结构化草稿，发布前请人工润色、核对事实与原创性，并遵守目标平台关于 AI 辅助创作的标注和内容规范。"));
    }

    // ---------------------------------------------------------------------
    // 正文生成
    // ---------------------------------------------------------------------

    private static final String[] OPENINGS = {
            "{city}的{weather}总是在天刚亮时先抵达。{name}推开{place}的门，像往常一样把一天排得满满当当。自从{motif}出现以后，熟悉的日子像被人悄悄抽走了一颗钉子。",
            "第二天{weather}还没有散。{name}把{motif}放在桌上，指尖碰到边缘时，心里掠过一阵说不清的预感。{companion}来得很早，像是一直等在门外。",
            "线索把{name}和{companion}带到了{place}外。{weather}压低了屋檐，{sensory}。{name}深吸一口气，先一步推开了门。",
            "这是{name}第一次认真打量{motif}。它安静地躺在掌心，看不出半点异常，可{name}知道，规则已经从暗处走到了明处。",
            "代价真正落下来的时候，没有雷声，也没有预兆。{name}站在{place}中央，忽然发现自己熟悉的东西缺了一块。",
            "{place}的灯在{weather}里显得很远。{name}和{companion}沿着新找到的线索往里走，谁都没有先开口。",
            "旧事像潮水一样退了又涨。{name}刚推开门，就看见{companion}站在屋里，神情像是已经等了很久。",
            "{name}原以为自己已经足够了解{companion}，直到那个被藏起来的秘密摊在灯下。屋子里很静，连呼吸都显得多余。",
            "天黑得比往常更早。{place}里只亮着一盏灯，{name}把{goal}拆成最后几件能做的事，一件一件写下来。",
            "关键的一夜终于来了。{weather}压着整座{city}，{name}站在{place}门前，手心里全是汗，却没有再往后退。",
            "事情结束后的第一个早晨，{weather}照常落在{place}的窗台上。{name}把门打开，让新鲜的风灌进来。",
            "日子重新有了固定的声音。{name}在{place}里忙完手头的事，抬头时，{companion}正从门外走进来。"
    };

    private static final String[] BEAT_PARAGRAPHS = {
            "{name}在{place}忙完手头最后一件活，正要关门，{motif}忽然从柜台缝隙里露了出来。它看起来平平无奇，却让{name}想起{past}。",
            "{name}把{motif}翻来覆去看了三遍，终于确认它不是偶然出现的。上面留着一处只有{name}才认得的记号，旁边还有一行很浅的字，提到了{force}。",
            "按着第一条线索，{name}和{companion}在{place}找到一处被忽略的角落。那里落着薄灰，灰上却有一道新鲜指痕，说明不久前有人来过。",
            "他们试着按线索往前推了一步，规则很快显形：{rule}。{name}盯着{motif}看了很久，第一次意识到，这不是普通的巧合。",
            "验证规则的代价来得比想象中快：{cost}。{name}站在原地缓了好一会儿，才把涌上来的空落感压回去。",
            "线索在{place}汇到一处，指向一个被所有人绕开的答案：{secret}。{companion}的脸色变了，像是早就猜到，又一直不敢确认。",
            "旧事没有敲门就走了进来。{name}发现{companion}最近总在回避同一个问题，而那个问题恰好与{force}有关。两个人之间的空气一下子紧了起来。",
            "在又一次试探后，{companion}终于停下脚步：“有件事我该早点告诉你。”秘密说出口，{name}才知道对方这些天的沉默并不是退缩，而是不知道怎样开口。",
            "天色暗下来，{place}外的声音一点点变少。{name}把已经知道的线索重新排在桌上，发现所有枝节最后都指向同一个选择：{goal}。",
            "最后的时刻到来。{name}站在{place}，手里握着{motif}。{force}近在眼前，退路已经合上；{name}深吸一口气，把心里反复掂量过的话说出了口。",
            "一切结束后，{name}回到{place}。桌上还留着旧茶渍和没来得及收好的工具，阳光落下来，像替这间屋子轻轻翻过了一页。",
            "日子慢慢有了新的秩序。{name}开始学着在{place}里接待新的来客，也学着把{motif}放在看得见、却不再时刻攥紧的地方。"
    };

    private static final String[] BEAT_TWISTS = {
            "那天夜里，{name}第一次梦见{motif}。梦里有人背对着自己，把一句没说完的话轻轻放回桌上。",
            "就在他们准备离开时，{motif}上浮出一行新的痕迹，指向{companion}一直回避的名字。",
            "他们原以为找到了规则，回到{place}才发现，真正的变化才刚刚开始。",
            "{name}试着按规则做了一次小小的验证，代价很快出现：{costShort}。",
            "{name}终于承认，自己害怕的不是失去，而是失去以后再也想不起当初为什么坚持。",
            "线索在此刻对上：{secretShort}。{name}看着{companion}，第一次不知道该不该继续问下去。",
            "争执没有结果。{companion}离开前只留下一句：“如果你一定要知道，今晚来{place}。”",
            "秘密说出口后，屋子里的空气反而松了一点。{companion}低声说：“我不是想骗你，我只是不知道该怎么开口。”",
            "最后准备做完时，{name}把{motif}放回原处，心里忽然安静下来。答案已经在那里，只等天亮。",
            "当{name}终于迈出那一步，周围的声响仿佛也停了一瞬。随后，一切开始向前滚动，再没有回头的余地。",
            "{name}把旧物一件件收好，留下最必要的那一件摆在明处。新的日子需要一点新的秩序。",
            "傍晚关门前，{name}在门缝里发现一封没有落款的信。信封上的收件人，正是{name}。"
    };

    private static final String[] HOOK_NARR = {
            "{name}握紧{motif}，隐约觉得，{companion}的出现并不是偶然。",
            "{companion}望向门外，声音很轻：“倒计时已经开始，你确定还要往下走吗？”",
            "可他们谁也没想到，{force}比线索先一步找上了门。",
            "{name}低头看着自己的手，第一次真切地感到，这件事不会轻易放过自己。",
            "退路在身后慢慢合上。{name}知道，下一次选择不会再有折中的余地。",
            "所有偶然在此刻对上了同一条线。可线的那一头，牵着的人竟然是自己。",
            "窗外，{weather}又厚了一层。{name}望着{companion}离开的方向，久久没有动。",
            "“明天，”{companion}说，“无论你选什么，我都陪你走完。”",
            "天快亮了。{name}把灯吹灭，屋里只剩{motif}泛着一点微光。",
            "最后一枚伏笔落地。故事从这里开始，再也回不到从前。",
            "门外传来新的脚步声。{name}抬起头，发现来的人带着一封没有署名的信。",
            "“下一封信来了。”{companion}说。{name}接过信，指尖触到一行微凉的字。"
    };

    private static final String[] FILLERS = {
            "{sensory}。{name}把{motif}放回桌面，又往窗边挪了半寸，像在给它找一个更合适的位置。",
            "{companion}把刚才的话在心里过了一遍，才慢慢开口：“{dialogue2}”声音不大，却让屋里一下子安静下来。",
            "{name}想起{pastDetail}。那时候的{name}以为，只要把手头的事一件件做好，日子就会自己走向安稳。",
            "很多细小的痕迹，单独看都不起眼，放在一起却像一条慢慢收紧的线。{name}顺着线往回找，发现最早的那一处异常，其实早在事情刚发生的那天就已出现。",
            "“如果现在停下，会不会轻松一点？”{name}问。{companion}没有敷衍，只如实说：“会。但你会一直惦记着没走完的那一步。”",
            "{name}把{clue}拿在手里，对着光看了很久。边缘的磨痕很新，不像是多年前留下的东西；有人最近来过，而且不想被看见。",
            "窗外的{weather}轻轻擦过玻璃。{name}忽然发现，{companion}说话时会下意识看向{place}最深处的角落，那里一定还藏着什么。",
            "桌上的{objectDetail}都没有动过，却让{name}生出一种奇怪的踏实。至少在这一刻，还有熟悉的东西留在原处。",
            "时间一点点往前走。{name}在心里算着，距离{deadline}已经不远。越到最后，越不能只凭一腔急劲做事。",
            "{wonder}",
            "{name}把已知的线索从头到尾复述了一遍。说到{force}时，{companion}忽然打断：“等等，你刚才说的那一点，和前面的话对不上。”",
            "退回去很容易：把{motif}放回原处，当作什么都没发生，明天照常开门。可{name}知道，有些门一旦看见，就再也无法假装它不存在。",
            "空气里浮着很淡的{weather}气息。{name}和{companion}谁都没有再催谁，只把眼前这一步认真走完。",
            "“你怕吗？”{companion}问。{name}想了想，说：“怕。但比起怕，我更不想让这件事烂在这里，没人收尾。”",
            "{name}低头看了看自己的手。这双手过去只擅长处理看得见的裂痕，如今却要学着接住那些看不见的缺口。",
            "{place}外传来说话声和脚步声，很快又远了。{name}把门掩上，让屋里重新只剩下呼吸和纸张摩擦的轻响。"
    };

    private String buildChapterBody(int ordinal, int total, NovelProject.ChapterOutline outline, int targetWords, StoryBible b, Random rnd) {
        int[] beats = beatsFor(total);
        int beat = beats[Math.min(ordinal, beats.length - 1)];
        GenreKit k = b.k;
        List<String> paras = new ArrayList<>();

        paras.add(token(OPENINGS[beat % OPENINGS.length], b));
        paras.add(token(BEAT_PARAGRAPHS[beat % BEAT_PARAGRAPHS.length], b));

        String d1 = k.dialogues[Math.abs(ordinal + beat) % k.dialogues.length];
        paras.add(token("“{dialogue}”{companion}说。{name}没有立刻接话，只把{motif}往掌心收了收。", b).replace("{dialogue}", d1));

        paras.add(token("{sensory}。{name}把这些声音和气味一一记在心里。做{role}久了，{name}习惯先看清眼前，再决定下一步往哪里走。", b));
        paras.add(token("“你还要继续吗？”{companion}问。{name}没有马上回答。{weather}在门外慢慢移动，把两个人的影子拉得很近。", b));
        paras.add(token("{name}忽然明白，{ruleShort}并不是一句吓人的告诫。它更像一张写明了价格的账单：想得到答案，就得先承认自己会失去什么。", b));
        paras.add(token("{name}把{motif}收好，又把桌上的东西归回原位。很多决定就是在这样细小的动作里做出来的：看起来平静，心里却已经换了方向。", b));

        // 目标字数约前 82% 时补齐中段，保留转折与钩子作为收尾
        int guard = 0;
        int fillIndex = Math.abs(rnd.nextInt(FILLERS.length));
        while (estimateWords(paras) < targetWords * 0.78 && guard < 18) {
            String template = FILLERS[fillIndex % FILLERS.length];
            String d2 = k.dialogues[Math.abs(fillIndex + ordinal + 3) % k.dialogues.length];
            String fp = token(template, b).replace("{dialogue2}", d2);
            if (!paras.contains(fp)) paras.add(fp);
            fillIndex++;
            guard++;
        }

        paras.add(token(BEAT_TWISTS[beat % BEAT_TWISTS.length], b));

        // 如字数仍不足则追加第二轮细节，不重复段落
        guard = 0;
        while (estimateWords(paras) < targetWords * 0.93 && guard < 20) {
            String template = FILLERS[(fillIndex + guard * 3) % FILLERS.length];
            String d2 = k.dialogues[Math.abs(fillIndex + guard + ordinal + 5) % k.dialogues.length];
            String fp = token(template, b).replace("{dialogue2}", d2);
            if (!paras.contains(fp)) paras.add(fp);
            guard++;
        }

        paras.add(token(HOOK_NARR[beat % HOOK_NARR.length], b));

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < paras.size(); i++) {
            if (i > 0) sb.append("\n\n");
            sb.append(paras.get(i));
        }
        return sb.toString();
    }

    private int estimateWords(List<String> paras) {
        int n = 0;
        for (String s : paras) n += NovelProject.countChineseWords(s);
        return n;
    }
}