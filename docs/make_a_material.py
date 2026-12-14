# -*- coding: utf-8 -*-
"""生成成员 A 的设计素材 DOCX：图 2、图 3、问题/计算/结构模型、框架三处模式、契约与测试证据。"""
import os

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)
OUT = os.path.join(HERE, "A-框架设计素材.docx")
FIG2 = os.path.join(HERE, "figures", "图2-框架核心结构模型图.png")
FIG3 = os.path.join(HERE, "figures", "图3-Bean创建及注入时序图.png")

BODY = "宋体"
HEAD = "黑体"
ACCENT = RGBColor(0x1F, 0x3B, 0x63)
GREY = RGBColor(0x55, 0x55, 0x55)
HDR_FILL = "DCE6F2"
ALT_FILL = "F2F5FA"
CODE_FILL = "F5F7FA"


# ---------------- 基础样式 ----------------
def set_run_font(run, name=BODY, size=None, bold=None, color=None, italic=None):
    run.font.name = name
    rpr = run._element.get_or_add_rPr()
    rf = rpr.find(qn("w:rFonts"))
    if rf is None:
        rf = OxmlElement("w:rFonts")
        rpr.append(rf)
    latin = "Times New Roman" if name == BODY else name
    rf.set(qn("w:ascii"), latin)
    rf.set(qn("w:hAnsi"), latin)
    rf.set(qn("w:eastAsia"), name)
    if size is not None:
        run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic
    if color is not None:
        run.font.color.rgb = color


def setup(doc):
    sec = doc.sections[0]
    sec.page_width, sec.page_height = Cm(21.0), Cm(29.7)
    sec.left_margin = sec.right_margin = Cm(2.3)
    sec.top_margin, sec.bottom_margin = Cm(2.4), Cm(2.2)

    normal = doc.styles["Normal"]
    normal.font.name = BODY
    normal.font.size = Pt(10.5)
    rpr = normal.element.get_or_add_rPr()
    rf = rpr.find(qn("w:rFonts"))
    if rf is None:
        rf = OxmlElement("w:rFonts")
        rpr.append(rf)
    rf.set(qn("w:eastAsia"), BODY)
    pf = normal.paragraph_format
    pf.line_spacing = 1.32
    pf.space_after = Pt(4)

    for name, size in (("Heading 1", 14.5), ("Heading 2", 12), ("Heading 3", 10.8)):
        st = doc.styles[name]
        st.font.name = HEAD
        st.font.size = Pt(size)
        st.font.bold = True
        st.font.color.rgb = ACCENT
        rpr = st.element.get_or_add_rPr()
        rf = rpr.find(qn("w:rFonts"))
        if rf is None:
            rf = OxmlElement("w:rFonts")
            rpr.append(rf)
        for a in ("w:eastAsia", "w:ascii", "w:hAnsi"):
            rf.set(qn(a), HEAD)
        st.paragraph_format.space_before = Pt(11 if name == "Heading 1" else 8)
        st.paragraph_format.space_after = Pt(4)
        st.paragraph_format.keep_with_next = True


def footer(section, left_text):
    p = section.footer.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run(left_text + "    第 ")
    set_run_font(r, size=8.5, color=GREY)
    run = p.add_run()
    set_run_font(run, size=8.5, color=GREY)
    b = OxmlElement("w:fldChar"); b.set(qn("w:fldCharType"), "begin")
    i = OxmlElement("w:instrText"); i.set(qn("xml:space"), "preserve"); i.text = " PAGE "
    s = OxmlElement("w:fldChar"); s.set(qn("w:fldCharType"), "separate")
    t = OxmlElement("w:t"); t.text = "1"
    e = OxmlElement("w:fldChar"); e.set(qn("w:fldCharType"), "end")
    for el in (b, i, s, t, e):
        run._r.append(el)
    r3 = p.add_run(" 页")
    set_run_font(r3, size=8.5, color=GREY)


def shade(cell, color):
    tcpr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear"); shd.set(qn("w:color"), "auto"); shd.set(qn("w:fill"), color)
    tcpr.append(shd)


def cell_text(cell, text, bold=False, size=9, align=WD_ALIGN_PARAGRAPH.LEFT):
    cell.text = ""
    for idx, line in enumerate(str(text).split("\n")):
        p = cell.paragraphs[0] if idx == 0 else cell.add_paragraph()
        p.alignment = align
        p.paragraph_format.space_after = Pt(0.5)
        p.paragraph_format.line_spacing = 1.1
        r = p.add_run(line)
        set_run_font(r, size=size, bold=bold)


def table(doc, headers, rows, widths, size=9, first_center=False):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    layout = OxmlElement("w:tblLayout"); layout.set(qn("w:type"), "fixed")
    t._tbl.tblPr.append(layout)
    trpr = t.rows[0]._tr.get_or_add_trPr()
    th = OxmlElement("w:tblHeader"); th.set(qn("w:val"), "true"); trpr.append(th)
    for i, h in enumerate(headers):
        c = t.rows[0].cells[i]
        c.width = Cm(widths[i])
        shade(c, HDR_FILL)
        cell_text(c, h, bold=True, size=size, align=WD_ALIGN_PARAGRAPH.CENTER)
    for ri, row in enumerate(rows):
        cells = t.add_row().cells
        for i, v in enumerate(row):
            cells[i].width = Cm(widths[i])
            if ri % 2 == 1:
                shade(cells[i], ALT_FILL)
            al = WD_ALIGN_PARAGRAPH.CENTER if (i == 0 and first_center) else WD_ALIGN_PARAGRAPH.LEFT
            cell_text(cells[i], v, size=size, align=al)
    for row in t.rows:
        for i, c in enumerate(row.cells):
            c.width = Cm(widths[i])
    return t


def para(doc, text, size=10.5, indent=True, space_after=4, bold=False):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(space_after)
    if indent:
        p.paragraph_format.first_line_indent = Pt(size * 2)
    r = p.add_run(text)
    set_run_font(r, size=size, bold=bold)
    return p


def rich(doc, parts, size=10.5, indent=True):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(4)
    if indent:
        p.paragraph_format.first_line_indent = Pt(size * 2)
    for text, bold in parts:
        r = p.add_run(text)
        set_run_font(r, size=size, bold=bold)
    return p


def bullet(doc, text, prefix=None, size=10.5):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.left_indent = Cm(0.85)
    p.paragraph_format.first_line_indent = Cm(-0.35)
    p.paragraph_format.line_spacing = 1.3
    if prefix:
        r0 = p.add_run(prefix)
        set_run_font(r0, size=size, bold=True)
    r = p.add_run(text)
    set_run_font(r, size=size)
    return p


def caption(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(6)
    p.paragraph_format.space_after = Pt(3)
    r = p.add_run(text)
    set_run_font(r, size=9, bold=True, color=ACCENT)


def note(doc, text, size=8.6):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(2)
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.left_indent = Cm(0.4)
    p.paragraph_format.line_spacing = 1.25
    r = p.add_run(text)
    set_run_font(r, size=size, color=GREY)


def code_block(doc, text):
    t = doc.add_table(rows=1, cols=1)
    t.autofit = False
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    layout = OxmlElement("w:tblLayout"); layout.set(qn("w:type"), "fixed")
    t._tbl.tblPr.append(layout)
    cell = t.rows[0].cells[0]
    cell.width = Cm(16.2)
    shade(cell, CODE_FILL)
    cell.text = ""
    for idx, line in enumerate(text.split("\n")):
        p = cell.paragraphs[0] if idx == 0 else cell.add_paragraph()
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.line_spacing = 1.05
        r = p.add_run(line if line else " ")
        set_run_font(r, name="Consolas", size=9)
    # 细边框
    tblpr = t._tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right"):
        el = OxmlElement(f"w:{edge}")
        el.set(qn("w:val"), "single"); el.set(qn("w:sz"), "4")
        el.set(qn("w:space"), "0"); el.set(qn("w:color"), "C9D3E0")
        borders.append(el)
    tblpr.append(borders)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


# ---------------- 文档 ----------------
doc = Document()
setup(doc)
footer(doc.sections[0], "成员 A 交付｜MiniSpring 框架内核设计与实现")

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_before = Pt(16)
p.paragraph_format.space_after = Pt(2)
r = p.add_run("MiniSpring 框架内核设计与实现")
set_run_font(r, name=HEAD, size=21, bold=True, color=ACCENT)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_after = Pt(3)
r = p.add_run("成员 A 交付：图 2、图 3 · 问题/计算/结构模型 · 框架三处设计模式 · 接口契约 · 测试证据")
set_run_font(r, size=10, color=GREY)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_after = Pt(10)
r = p.add_run("《软件开发框架与设计模式实践》综合大作业｜对应任务书 A-01—A-09")
set_run_font(r, size=9.5, color=GREY)

note(doc,
     "使用说明：本文件是成员 A 的规范素材，供成员 C 按总设计文档的章节顺序摘编或整段并入。"
     "第 5、6 节的图已按 200 dpi 生成，可直接插入 Word；第 3—4 节的规则表与结构说明对应任务书"
     "“四模型”中的问题模型、计算模型（框架侧）与结构模型；第 7 节对应十一处模式中框架侧的三处。"
     "文中所有测试结果均为本机 mvn clean verify 的真实输出（见第 9 节）。")

# ============ 1 ============
doc.add_heading("一、交付范围", level=1)
para(doc,
     "按小组分工，成员 A 负责容器内核这条纵向闭环：显式注册与定义查找、构造器依赖注入、"
     "singleton/prototype、初始化与销毁、循环依赖检测、外观装配，以及配套的 T01—T08 测试与"
     "两项异常测试。A 同时为成员 B 预留了两个明确接缝（对象增强、获取装饰），使 AOP 与访问统计"
     "可以在不改动容器创建流程的前提下接入。")

caption(doc, "表 1  成员 A 的工作包与产出")
table(doc,
      ["编号", "任务", "产出与验证"],
      [
          ["A-01", "冻结公共 API 与包结构；定义四个注解；抽出 BeanFactory 获取接口",
           "第 8 节接口契约；BeanFactory / BeanFactoryDecorator 接缝"],
          ["A-02", "BeanDefinition 与注册表：名称唯一、重复注册报错、只存元数据",
           "注册表实现；异常测试①"],
          ["A-03", "容器状态机 NEW→RUNNING→CLOSED；close 幂等",
           "MiniApplicationContext 状态校验；异常测试②"],
          ["A-04", "构造器注入：唯一 public 构造器、类型候选、@Qualifier、类型不兼容报错",
           "T04、T05、T06（含两条失败路径）"],
          ["A-05", "循环依赖检测与创建标记复位", "T07：完整路径 + 失败后可继续工作"],
          ["A-06", "Scope 策略接口 + 两个实现；对外对象与目标对象分离",
           "T02、T03：对象身份断言"],
          ["A-07", "@Init/@Destroy 次数、逆序销毁、异常后继续清理、prototype 不销毁",
           "T08（三条测试）"],
          ["A-08", "外观装配；对外 getBean 走 BeanFactory 接口与装饰链",
           "MiniApplicationContext + BeanFactoryDecorator"],
          ["A-09", "图 2、图 3；问题/计算/结构模型；框架三处模式；测试证据",
           "本文件第 3—7、9 节"],
      ],
      widths=[1.4, 7.6, 7.2])

# ============ 2 问题模型 ============
doc.add_heading("二、问题模型：框架替业务消除了哪些重复劳动", level=1)
para(doc,
     "如果把 MiniSpring 拿掉，两个业务应用里会反复出现同一批代码：在某处 new 出协作对象、"
     "把它们按构造器串起来、决定谁是全局唯一谁要每次新建、在合适的时候执行初始化和清理、"
     "为了打日志和计时给业务方法套上重复的 try/finally。这些代码与业务规则无关，却随业务对象"
     "数量线性增长，而且每加一个对象就要改动装配代码。框架要消除的正是这类“与业务无关但必须写”的劳动。")

caption(doc, "表 2  重复劳动与框架职责的对应关系")
table(doc,
      ["业务开发中的重复劳动", "框架提供的机制", "对应设计元素"],
      [
          ["手工 new 协作对象并按构造器串联", "构造器依赖注入：按类型或 @Qualifier 自动解析并递归创建",
           "DefaultBeanFactory#resolveArguments"],
          ["散落各处的对象创建语句，无法统一替换实现", "显式注册 + 按名称/类型查找",
           "BeanDefinitionRegistry、BeanFactory"],
          ["不确定某对象该全局唯一还是每次新建", "作用域策略：singleton / prototype", "Scope 及两个实现"],
          ["连接池、缓存等需要初始化与关闭", "@Init / @Destroy 回调，关闭时逆序清理",
           "LifecycleManager"],
          ["每个业务方法重复写日志与耗时统计", "接口代理 + 拦截器链，业务类零改动", "BeanEnhancer 接缝（成员 B 实现）"],
          ["装配逻辑散落在业务代码，难以统一调整", "外观：一个入口完成注册、启动、获取、关闭", "MiniApplicationContext"],
      ],
      widths=[5.4, 6.4, 4.4])

para(doc, "边界判断：哪些属于框架、哪些必须留给业务，本项目的划分如下。", bold=True, indent=False)
bullet(doc, "对象“如何被创建与装配”属于框架；对象“创建出来做什么”属于业务。", prefix="框架负责通用机制：")
bullet(doc, "登记一条场地记录、计算 14/30 天借期、判断图书状态是否允许借出，全部留在业务模块。", prefix="业务负责领域规则：")
bullet(doc, "Book、BorrowRecord 这类领域数据由业务代码直接 new，不注册为 Bean——它们没有需要容器管理的依赖与生命周期，"
            "强行注册只会让容器变成“什么都要管的上帝类”。", prefix="领域数据不进容器：")
para(doc,
     "这条边界也解释了为什么 minispring-core 绝不能反向依赖 demo 模块：一旦内核认识 VenueService 或 Book，"
     "“通用容器”就退化成“这两个示例的专用装配器”，新增第三个业务时必须改内核。依赖方向只能是"
     "业务 → 内核，内核只认识 Class 与注解，不认识任何业务类型。")

# ============ 3 计算模型 ============
doc.add_heading("三、计算模型：Bean 获取如何转化为可判定规则", level=1)
para(doc,
     "计算模型规定“给定输入与当前状态，应当得到什么结果、产生哪些状态变化”。本节以“容器获取一个 Bean”"
     "为主线，把任务书 4.1—4.3 的语义写成可判定的规则，而不是用类图或调用轨迹代替。")

doc.add_heading("3.1 输入、输出与状态", level=2)
caption(doc, "表 3  获取操作的输入输出")
table(doc,
      ["要素", "内容"],
      [
          ["输入", "获取方式（名称或类型）、容器状态（NEW/RUNNING/CLOSED）、注册表内容、"
                   "已缓存的单例对外对象、当前创建路径（用于循环检测）"],
          ["输出", "某个 Bean 的对外对象（可能为代理）；或一个明确的异常（缺失/歧义/类型不符/循环/状态非法）"],
          ["状态变化", "首次获取 singleton：新增一条单例缓存 + 一条销毁计划记录；"
                       "获取 prototype：不改变容器状态；失败：不产生任何缓存或销毁记录"],
          ["不变式", "① 单例缓存只含创建成功的对象；② 创建路径在成功与失败后都必须为空；"
                     "③ 销毁计划只含“初始化已完成”的 singleton 目标对象；④ 统计口径只在对外入口计数"],
      ],
      widths=[3.2, 13.0])

doc.add_heading("3.2 查找规则", level=2)
caption(doc, "表 4  按名称与按类型的判定规则")
table(doc,
      ["情形", "判定", "结果"],
      [
          ["名称在注册表中", "精确匹配，不做模糊或前缀匹配", "返回该定义的对外对象"],
          ["名称不存在", "注册表返回空", "NoSuchBeanException，消息附当前已注册名称"],
          ["按类型：0 个候选", "无实现类可赋值给请求类型", "NoSuchBeanException，提示依赖必须显式注册"],
          ["按类型：1 个候选", "唯一实现类可赋值", "返回其对外对象，并校验对象确实是该类型"],
          ["按类型：多个候选", "≥2 个实现类可赋值且无 @Qualifier", "AmbiguousBeanException，列出全部候选名称"],
          ["参数带 @Qualifier", "按名称取定义后校验类型兼容", "成功，或类型不兼容报 DependencyTypeMismatchException"],
          ["@Qualifier 名称不存在", "名称查不到", "NoSuchBeanException（与“类型不兼容”区分开）"],
          ["对外对象类型不符", "定义命中的实现类可赋值，但对象是接口代理", "BeanTypeMismatchException，提示应声明业务接口"],
      ],
      widths=[4.0, 6.6, 5.6])

doc.add_heading("3.3 作用域决策与对象身份", level=2)
caption(doc, "表 5  作用域对“是否复用”的判定")
table(doc,
      ["作用域", "第一次请求", "后续请求", "容器是否保存对象", "关闭时是否销毁"],
      [
          ["SINGLETON", "创建目标对象 → @Init → 增强 → 缓存对外对象", "直接返回同一缓存引用\n（代理则返回同一代理）",
           "是（对外对象 + 目标对象两份引用）", "是，按初始化完成顺序逆序"],
          ["PROTOTYPE", "创建目标对象 → @Init → 增强 → 返回", "重新创建并重新执行 @Init",
           "否（不持有引用）", "否，由调用方负责"],
      ],
      widths=[2.4, 5.2, 3.6, 2.8, 2.2])
para(doc,
     "两份引用的必要性：对外对象可能是代理，而 @Destroy 必须在真实实例上执行——"
     "代理上的调用会再次进入拦截器链，把“关连接”这类清理动作也计时、记日志，语义就错了。"
     "因此容器同时保存“目标对象（用于销毁）”与“对外对象（用于返回）”，二者不混为一谈。")

doc.add_heading("3.4 循环依赖与失败恢复", level=2)
para(doc,
     "构造器注入的创建过程是一个带记忆的深度优先展开。容器维护一个有序的“当前创建路径”；"
     "进入某个 Bean 的创建时压入名称，结束时（无论成功或抛异常）弹出。若压入前发现名称已在路径中，"
     "即判定为环，并直接把路径打印出来。")
code_block(doc,
           "获取(name):\n"
           "    def ← 注册表.getRequired(name)          // 缺失即报错，不创建占位对象\n"
           "    scope ← 依 def.scope 选择单例/原型策略\n"
           "    return scope.get(name, () -> 创建(def))\n"
           "\n"
           "创建(def):\n"
           "    if name ∈ 创建路径: throw 循环依赖(路径 + name)\n"
           "    创建路径.add(name)\n"
           "    try:\n"
           "        target ← 反射实例化(def)              // 唯一 public 构造器\n"
           "        for 每个构造器参数 p:\n"
           "            参数依赖 ← Quartifier ? 按名称 : 按类型(0→缺失, 多→歧义)\n"
           "            递归 获取(参数依赖)                  // 内部解析不经过统计装饰器\n"
           "        @Init(target)\n"
           "        若 singleton: 登记销毁计划(target)    // 初始化成功才登记\n"
           "        exposed ← 增强器.enhance(target)      // 默认原样返回\n"
           "        return exposed\n"
           "    finally:\n"
           "        创建路径.remove(name)                  // 失败也必须复位")
note(doc, "说明：上面为便于阅读的伪代码，实际实现见 DefaultBeanFactory#create / #instantiate / #resolveArgument。")

caption(doc, "表 6  失败时的不变式（每条都有对应测试）")
table(doc,
      ["失败类型", "不得发生的事", "由哪项测试验证"],
      [
          ["构造器或 @Init 抛异常", "失败对象不得进入单例缓存；创建路径不得残留标记", "T08 第三条（初始化失败不进入销毁计划）"],
          ["依赖缺失", "不得向参数注入 null；不得静默 new 一个未注册对象", "异常测试：缺失依赖报缺失"],
          ["循环依赖", "不得自动“解决”；失败后容器仍可创建其他 Bean", "T07"],
          ["重复注册", "不得覆盖已有定义", "异常测试①"],
          ["关闭后获取", "不得从已关闭容器返回对象", "异常测试②"],
      ],
      widths=[4.6, 8.4, 3.2])

# ============ 4 结构模型 ============
doc.add_heading("四、结构模型：模块边界、职责与依赖方向", level=1)
doc.add_heading("4.1 模块与不可逆的依赖边界", level=2)
para(doc,
     "四个模块的依赖方向只有一种：demo-venue、demo-library、minispring-tests 依赖 minispring-core，"
     "core 只依赖 JDK。这条边一旦反向（core 认识某个 demo 类），框架就无法再用于第三个业务，"
     "也无法单独测试——因此它是结构上的硬约束，而不是风格偏好。")
caption(doc, "图 1  模块结构与依赖方向（由成员 C 汇总，此处仅说明 A 侧的边界）")
rect = doc.add_table(rows=1, cols=1)
rect.autofit = False
c = rect.rows[0].cells[0]
c.width = Cm(16.2)
shade(c, CODE_FILL)
c.text = ""
lines = [
    "demo-venue ─┐",
    "demo-library ─┼─→ minispring-tests ─→ minispring-core ─→ JDK 21（仅标准库）",
    "             └─→ minispring-core",
    "",
    "core 的 pom 中没有任何业务依赖，也不含 spring / guice 坐标；core 源码不出现 demo 包名。",
]
for idx, line in enumerate(lines):
    p = c.paragraphs[0] if idx == 0 else c.add_paragraph()
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.1
    r = p.add_run(line if line else " ")
    set_run_font(r, name="Consolas", size=8.6)
doc.add_paragraph().paragraph_format.space_after = Pt(2)

doc.add_heading("4.2 关键接口与职责", level=2)
caption(doc, "表 7  核心类型的职责与依赖")
table(doc,
      ["类型", "职责", "依赖", "刻意不做的事"],
      [
          ["MiniApplicationContext", "外观与状态机；组合各子系统并对外提供统一入口",
           "注册表、工厂、装饰器、增强器", "不实现创建细节，不直接操作单例缓存"],
          ["BeanFactory（接口）", "统一的两条获取操作，可被装饰", "无", "不暴露注册、生命周期、统计"],
          ["DefaultBeanFactory", "查找、构造、注入、作用域调度、生命周期触发",
           "注册表、Scope、LifecycleManager、BeanEnhancer", "不统计访问、不生成代理"],
          ["BeanDefinitionRegistry", "保存与查询元数据；名称唯一", "无", "不创建对象、不缓存实例"],
          ["Scope / 两个实现", "同一次请求是否复用对象的策略", "无", "不负责创建，只调用 creator"],
          ["LifecycleManager", "执行 @Init、逆序执行 @Destroy、汇总清理失败", "无",
           "不决定何时创建，只被工厂调用"],
          ["BeanEnhancer（接缝）", "创建后决定对外对象（不增强 / 代理）", "无",
           "不参与依赖解析与缓存决策"],
          ["BeanFactoryDecorator（接缝）", "启动时包装获取链路（如统计）", "BeanFactory", "不改动被装饰者的任何逻辑"],
      ],
      widths=[3.8, 5.6, 3.6, 3.2])

doc.add_heading("4.3 哪些对象归容器管，哪些不归", level=2)
para(doc,
     "容器管理的是“有协作依赖、需要统一生命周期或需要横切增强”的服务型对象：场地服务、通知器、"
     "借阅工作流、策略、状态对象、事件发布器、监听器。由业务直接 new 的是领域数据：Book、借阅请求、"
     "借阅记录、回执字符串。判断标准不是“是不是对象”，而是“它是否需要容器提供的能力”。"
     "领域数据没有注入需求，也不该被容器缓存或代理，把它们注册进去只会让作用域与生命周期语义变模糊。")

doc.add_heading("4.4 为“将来加入自动扫描”预留的接入点", level=2)
para(doc,
     "本组基础方案只做显式注册，未实现 @Component 扫描。但结构上已经保证扫描可以“只增加定义来源”："
     "ComponentScanner 的产物是 BeanDefinition，交给同一个 BeanDefinitionRegistry；之后的创建、"
     "构造器注入、作用域、生命周期、代理完全复用现有流程。因此接入扫描不需要修改 DefaultBeanFactory 一行代码，"
     "也不允许扫描器自己 new 对象、自己执行 @Init、自己造代理——那样会出现两套创建机制，"
     "作用域与生命周期语义立刻分叉。这也是“发现/注册”与“创建/装配”必须分成两段的原因。")

# ============ 5 图2 ============
doc.add_heading("五、图 2：框架核心结构模型图", level=1)
para(doc,
     "下图展示容器各子系统的职责与主要依赖。读图要点：外观只做组合与状态控制；默认工厂是唯一同时接触"
     "注册表、作用域、生命周期与增强器的组件；两个虚线框是成员 B 的接入位置，它们通过接口插入，"
     "不改变任何实线框内部的代码。")
p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_before = Pt(4)
p.paragraph_format.space_after = Pt(2)
p.add_run().add_picture(FIG2, width=Cm(16.2))
caption(doc, "图 2  框架核心结构模型图（成员 A 绘制）")
note(doc,
     "图源文件：docs/figures/图2-框架核心结构模型图.png；绘制脚本 docs/figures/make_figures.py，可改字重排后重新导出。")

# ============ 6 图3 ============
doc.add_heading("六、图 3：Bean 创建及注入时序图", level=1)
para(doc,
     "以“应用获取一个带依赖的 singleton 服务”为例。正常路径的关键次序是：先查定义（不创建）、"
     "再问作用域（是否已有缓存）、未命中才创建、创建时递归解析依赖、实例化后执行 @Init、"
     "最后增强并缓存对外对象。异常路径有两处需要能讲清：依赖缺失/歧义在第 9 步抛出且不产生任何缓存；"
     "循环依赖在进入创建时即被拦截，路径直接打印给调用方。")
p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.paragraph_format.space_before = Pt(4)
p.paragraph_format.space_after = Pt(2)
p.add_run().add_picture(FIG3, width=Cm(16.2))
caption(doc, "图 3  Bean 创建及依赖注入时序图（成员 A 绘制）")
note(doc,
     "图源文件：docs/figures/图3-Bean创建及注入时序图.png。成员 B 接入代理后，第 12 步返回代理、"
     "第 13 步返回的即是该代理；成员 C 的两套业务装配均走同一条链路。")

# ============ 7 模式 ============
doc.add_heading("七、框架侧三处设计模式", level=1)
para(doc,
     "任务书要求每处模式说清四件事：解决什么问题、关键类与接口、一次可观察的执行过程、"
     "与最直接替代方案相比的收益与代价。以下三处均可在代码中现场指出。")

doc.add_heading("7.1 工厂思想：创建事先未知的 Bean 类型", level=2)
rich(doc, [("问题：", True), ("容器在编译期不知道会被注册哪些类，却要按运行时拿到的 Class 创建对象并注入依赖。", False)])
rich(doc, [("关键类：", True), ("DefaultBeanFactory#instantiate 与 #resolveArguments；输入是 BeanDefinition，"
                              "输出是已完成注入的目标对象。", False)])
rich(doc, [("可观察的执行过程：", True), ("注册 GreetingService 后 getBean(\"greeting\")，"
                                    "容器读取定义 → 取唯一 public 构造器 → 逐个参数解析 → Constructor#newInstance。"
                                    "全程没有出现任何具体业务类名。", False)])
rich(doc, [("收益与代价：", True), ("新增 Bean 类型零改动，容器对业务类型完全无知；代价是反射带来运行期才暴露的"
                              "类型问题（构造器不唯一、参数不可注入），因此本框架把这些情况都转成了带上下文的明确异常。", False)])
rich(doc, [("替代方案：", True), ("用 if/else 或 switch 按类名硬编码创建——这会把每个 demo 类写进内核，"
                            "直接违反“core 不依赖业务模块”的边界。", False)])

doc.add_heading("7.2 策略模式：singleton 与 prototype 的规则不同", level=2)
rich(doc, [("问题：", True), ("“同一名称是否复用对象”有两种规则，且将来可能增加新规则（如每线程一个）。", False)])
rich(doc, [("关键类：", True), ("Scope 接口（get(name, creator)）与 SingletonScope、PrototypeScope；"
                            "工厂只持有两个策略实例并按 ScopeType 选择。", False)])
rich(doc, [("可观察的执行过程：", True), ("对同一名称连续两次 getBean：singleton 返回同一引用且构造计数为 1；"
                                    "prototype 返回不同引用且构造计数为 2（T02、T03 断言）。", False)])
rich(doc, [("收益与代价：", True), ("新增作用域只需实现一个接口，工厂不改；代价是多一层间接调用，"
                              "阅读时需要跳到实现才能看到缓存行为。", False)])
rich(doc, [("替代方案：", True), ("在工厂里写 if (scope == SINGLETON) {...} else {...}——规则与创建逻辑混在一起，"
                            "每加一种作用域都要改工厂并回归全部创建路径。", False)])

doc.add_heading("7.3 外观模式：使用方不应操作多个容器子系统", level=2)
rich(doc, [("问题：", True), ("完成一次装配需要依次接触注册表、工厂、作用域、生命周期与增强器；"
                          "若让业务直接操作这些子系统，业务代码就会与容器内部结构耦合。", False)])
rich(doc, [("关键类：", True), ("MiniApplicationContext：对外只暴露 register/start/getBean/close 与统计快照，"
                            "内部组合其余组件并维护状态机。", False)])
rich(doc, [("可观察的执行过程：", True), ("业务侧只写四行——register 两个 Bean、start、getBean、调用业务方法；"
                                    "close 由 try-with-resources 触发，销毁顺序由容器负责。", False)])
rich(doc, [("收益与代价：", True), ("调用方与内部结构解耦，替换内部实现不影响业务；代价是外观容易膨胀成“什么都往里面塞”的上帝类，"
                              "因此本类只做组合与状态校验，不写创建与注入逻辑。", False)])
rich(doc, [("替代方案：", True), ("让业务直接 new DefaultBeanFactory 并自行管理 Scope 与生命周期——"
                            "等于把框架的内部结构写进每个业务入口。", False)])

# ============ 8 契约 ============
doc.add_heading("八、接口契约（A-01 冻结版本）", level=1)
caption(doc, "表 8  公共 API")
table(doc,
      ["方法", "语义", "主要错误"],
      [
          ["register(String name, Class<?> type, ScopeType scope)", "仅 NEW 状态可用；只保存定义，不创建对象",
           "ContainerStateException、BeanRegistrationException"],
          ["start()", "NEW → RUNNING；构建默认工厂并套上装饰器；不预创建单例", "ContainerStateException"],
          ["Object getBean(String name)", "按名称取对外对象，经装饰链", "NoSuchBeanException、ContainerStateException"],
          ["<T> T getBean(Class<T> type)", "按类型取唯一 Bean", "NoSuchBeanException、AmbiguousBeanException、BeanTypeMismatchException"],
          ["BeanAccessStats getBeanAccessStats()", "只读统计快照；未装配装饰器时返回零值", "ContainerStateException"],
          ["close()", "幂等；逆序销毁已初始化的单例；之后拒绝一切获取", "BeanDestructionException（清理失败时汇总）"],
      ],
      widths=[6.4, 6.2, 3.4])
para(doc, "四个注解的定义与语义（均 RUNTIME 保留）：", bold=True, indent=False)
bullet(doc, "@Qualifier(\"name\")：@Target(PARAMETER)，在已注册定义中按精确名称选择依赖。", prefix="@Qualifier：")
bullet(doc, "@Init：@Target(METHOD)，public、无参、void；实例化与注入完成后执行一次。", prefix="@Init：")
bullet(doc, "@Destroy：@Target(METHOD)，public、无参、void；关闭时按逆序执行一次。", prefix="@Destroy：")
bullet(doc, "@Monitored：@Target(METHOD)，标记需要增强的实现类 public 方法；语义由成员 B 的增强器读取。", prefix="@Monitored：")

doc.add_heading("8.1 为成员 B 预留的两个接缝", level=2)
para(doc, "B 接入 AOP 与统计时不需要改容器代码，只需实现下面两个接口并在构造容器时传入。")
caption(doc, "表 9  接缝契约")
table(doc,
      ["接缝", "签名", "约定"],
      [
          ["BeanEnhancer", "Object enhance(BeanDescriptor descriptor, Object target)",
           "返回 target 表示不增强；返回代理表示增强。容器无论是否增强都保存目标对象用于 @Destroy。"],
          ["BeanFactoryDecorator", "BeanFactory decorate(BeanFactory delegate)",
           "启动前传入；装饰器只做计数等附加动作，不得改变作用域与代理语义，失败仍抛原异常。"],
      ],
      widths=[3.4, 6.0, 6.6])
para(doc,
     "统计相关类型已在 core 中定义：BeanAccessStats（不可变记录，构造时校验 total = success + fail）与 "
     "BeanAccessMetrics（提供 snapshot()）。MetricsBeanFactory 同时实现 BeanFactory 与 BeanAccessMetrics，"
     "容器的 getBeanAccessStats() 通过 instanceof 判断是否具备统计能力——因此“不装配统计”仍是合法配置，"
     "DefaultBeanFactory 也不会退化为只打印统计的空壳。")

# ============ 9 测试 ============
doc.add_heading("九、测试证据与真实运行结果", level=1)
para(doc,
     "环境：Windows 11 + JDK 25（以 release 21 编译，字节码版本 21）+ Apache Maven 3.9.16 + JUnit 5.11.4。"
     "命令：在 minispring-project 目录执行 mvn clean verify。下表为本次真实运行结果，共 17 项全部通过。")
caption(doc, "表 10  T01—T08 与异常测试的执行结果")
table(doc,
      ["编号", "测试方法", "关键断言", "结果"],
      [
          ["T01", "t01_registerThenGetByNameAndInterfaceType", "按名称与按接口类型均可获取，且为同一对象", "PASS"],
          ["T02", "t02_singletonReturnsSameExposedObjectAndInitializesOnce", "同一引用；构造/初始化各 1 次；关闭销毁 1 次", "PASS"],
          ["T03", "t03_prototypeCreatesNewInstanceEachTime", "两次不同实例；初始化 2 次；容器不销毁", "PASS"],
          ["T04", "t04_constructorDependencyResolvedAndSingletonReused", "依赖非 null 且与容器中的单例同一引用", "PASS"],
          ["T05", "t05_ambiguousCandidatesWithoutQualifier", "报歧义并列出两个候选名称与修正提示", "PASS"],
          ["T06", "t06_qualifierSelectsExactCandidate", "注入 smsNotifier，删除歧义", "PASS"],
          ["T06", "t06_qualifierWithUnknownNameReportsMissing", "报缺失并给出已注册名称", "PASS"],
          ["T06", "t06_qualifierWithIncompatibleTypeReportsTypeMismatch", "名称存在但类型不兼容时报类型错误", "PASS"],
          ["T07", "t07_circularDependencyReportsPathAndResetsMarkers", "路径 cycleA→cycleB→cycleA；失败后仍可创建其他 Bean", "PASS"],
          ["T08", "t08_initDestroyOrderAndIdempotentClose", "init 正序、destroy 逆序；重复 close 不重复释放", "PASS"],
          ["T08", "t08_destroyFailureContinuesAndReports", "失败后继续清理其余单例并汇总异常", "PASS"],
          ["T08", "t08_initFailureExcludedFromDestroyPlan", "初始化失败的对象不进入销毁计划", "PASS"],
          ["异常①", "duplicateRegistrationRejected", "重复注册报错且原定义未被覆盖", "PASS"],
          ["异常②", "getBeanAfterCloseRejected", "关闭后获取被拒绝，状态为 CLOSED", "PASS"],
          ["额外", "registerAfterStartRejected", "start 后注册被拒绝", "PASS"],
          ["额外", "getBeanBeforeStartRejected", "start 前获取被拒绝", "PASS"],
          ["额外", "missingDependencyReportedInsteadOfNull", "缺失依赖报缺失而非注入 null", "PASS"],
      ],
      widths=[1.3, 7.4, 6.0, 1.3], size=8.6)
note(doc,
     "完整输出见 docs/构建与测试结果-A.md（含 mvn clean verify 摘要与逐项结果）。任务书要求至少两项异常测试，"
     "本组做了五项；本节只列 A 责任范围内的部分，T09—T18 由 B、C 补入。")

doc.add_heading("9.1 已知限制（如实记录）", level=2)
bullet(doc, "只保证单线程正确性；未做并发访问与统计的多线程一致性。")
bullet(doc, "仅支持“恰好一个 public 构造器”的构造器注入；不做字段注入、Setter 注入、集合注入、值类型与 Optional 参数。")
bullet(doc, "无 BeanPostProcessor 体系、无父子容器、无 lazy 注解、无 @Component 扫描（选做未实现）。")
bullet(doc, "不支持类代理、事务与切点表达式；增强语义完全交给成员 B 的接口代理实现。")
bullet(doc, "若增强阶段抛异常，目标对象已完成初始化并已登记销毁计划，会在 close 时被清理；这是“优先释放资源”的取舍，"
            "与“未返回给调用方的对象不销毁”不同，已在注释中说明。")
bullet(doc, "@Init/@Destroy 通过 getMethods 发现，方法注解不随继承传递：子类覆盖父类注解方法时需自行重新标注。")
bullet(doc, "统计依赖装饰器装配；未装配时 getBeanAccessStats() 返回零值快照（而非异常）。")

# ============ 10 交接 ============
doc.add_heading("十、交接事项", level=1)
caption(doc, "表 11  交给成员 B、C 的具体事项")
table(doc,
      ["对象", "待办", "已就绪的前提"],
      [
          ["成员 B", "实现 JDK 代理增强器与日志/计时拦截器链；实现 MetricsBeanFactory 并套用 BeanFactoryDecorator；"
                     "补 T09—T13 与“无接口却标注 @Monitored”异常测试；在图中把两个虚线框改为实线",
           "@Monitored 注解已定义；BeanEnhancer / BeanFactoryDecorator / BeanAccessStats / BeanAccessMetrics 均已就绪"],
          ["成员 C", "按本文件第 8 节契约装配两套业务；@Qualifier 选邮件实现；@Monitored 标在 reserve 等方法上；"
                     "注意 prototype 不销毁、按接口类型获取增强 Bean",
           "容器可通过 mvn clean verify；缺失/歧义/类型/循环四类错误已有明确异常类型可直接断言"],
          ["共同", "把本文件第 3—7 节并入总设计文档；图 2、图 3 直接使用 PNG；补充 T09—T18 后再统一生成最终测试结果",
           "本文件与图片均在 docs/ 目录，脚本可重跑"],
      ],
      widths=[2.4, 9.2, 4.6])

doc.save(OUT)
print("saved:", OUT)
