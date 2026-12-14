# -*- coding: utf-8 -*-
"""生成成员 A 的两张设计图：框架核心结构模型图、Bean 创建及注入时序图。

依赖：matplotlib + Windows 自带 SimHei 字体。输出 PNG 供设计文档直接插入。
运行：python make_figures.py
"""
import os

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib import font_manager as fm
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch, Rectangle

FONT = r"C:\Windows\Fonts\simhei.ttf"
if os.path.exists(FONT):
    fm.fontManager.addfont(FONT)
    plt.rcParams["font.family"] = "SimHei"
plt.rcParams["axes.unicode_minus"] = False

INK = "#1F2937"
ACCENT = "#1F3B63"
PENDING = "#B45309"
GREY = "#6B7280"
FILL_A = "#EDF2F9"
FILL_IF = "#E8F4F1"
FILL_B = "#FDF3E7"


def canvas(w, h):
    fig, ax = plt.subplots(figsize=(w, h))
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis("off")
    fig.subplots_adjust(left=0.01, right=0.99, top=0.99, bottom=0.01)
    return fig, ax


def check_bounds(fig, ax):
    """输出画布外的文字，避免导出后被裁掉（无法肉眼看图时的兜底检查）。"""
    fig.canvas.draw()
    renderer = fig.canvas.get_renderer()
    bad = []
    for text in ax.texts:
        bbox = text.get_window_extent(renderer=renderer)
        inv = ax.transData.inverted()
        (x0, y0), (x1, y1) = inv.transform([[bbox.x0, bbox.y0], [bbox.x1, bbox.y1]])
        if x0 < 0 or y0 < 0 or x1 > 100 or y1 > 100:
            bad.append((text.get_text()[:22], round(x0, 1), round(y0, 1), round(x1, 1), round(y1, 1)))
    for item in bad:
        print("  [越界文字]", item)
    return bad


def box(ax, x, y, w, h, title, subtitle=None, kind="a", fontsize=10.5):
    if kind == "a":
        edge, fill, style = ACCENT, FILL_A, "solid"
    elif kind == "if":
        edge, fill, style = "#0F766E", FILL_IF, "solid"
    elif kind == "b":
        edge, fill, style = PENDING, FILL_B, (0, (4, 3))
    else:
        edge, fill, style = GREY, "#F3F4F6", "solid"
    patch = FancyBboxPatch(
        (x, y), w, h,
        boxstyle="round,pad=0.6,rounding_size=1.2",
        linewidth=1.4, edgecolor=edge, facecolor=fill, linestyle=style, zorder=2,
    )
    ax.add_patch(patch)
    if subtitle:
        ax.text(x + w / 2, y + h * 0.64, title, ha="center", va="center",
                fontsize=fontsize, color=INK, fontweight="bold", zorder=3)
        ax.text(x + w / 2, y + h * 0.28, subtitle, ha="center", va="center",
                fontsize=fontsize - 2.2, color=GREY, zorder=3)
    else:
        ax.text(x + w / 2, y + h / 2, title, ha="center", va="center",
                fontsize=fontsize, color=INK, fontweight="bold", zorder=3)


def arrow(ax, x1, y1, x2, y2, label=None, style="solid", color=INK,
          lw=1.3, offset=(0, 1.4), fontsize=8.4):
    patch = FancyArrowPatch(
        (x1, y1), (x2, y2),
        arrowstyle="-|>", mutation_scale=13, linewidth=lw, color=color,
        linestyle="--" if style == "dashed" else "-", shrinkA=2, shrinkB=2, zorder=1.5,
    )
    ax.add_patch(patch)
    if label:
        ax.text((x1 + x2) / 2 + offset[0], (y1 + y2) / 2 + offset[1],
                label, ha="center", va="bottom", fontsize=fontsize, color=color, zorder=4)


# ----------------------------------------------------------------------
# 图 2：框架核心结构模型图
# ----------------------------------------------------------------------
def figure_structure(path):
    fig, ax = canvas(13.0, 7.8)

    box(ax, 31, 89, 38, 7.6, "应用 / 业务模块装配入口",
        "demo-venue、demo-library（成员 C）", kind="other", fontsize=10.5)
    box(ax, 18, 70, 64, 11.6, "MiniApplicationContext（外观）",
        "状态机 NEW → RUNNING → CLOSED · AutoCloseable · 统一 register/start/getBean/close",
        kind="a", fontsize=11)

    box(ax, 4, 50, 29, 12, "BeanDefinitionRegistry", "名称唯一 · 只存元数据", kind="if")
    box(ax, 40, 50, 29, 12, "BeanFactory（接口）", "getBean(String) / getBean(Class)", kind="if")
    box(ax, 76, 50, 21, 12, "MetricsBeanFactory", "统计装饰器 · 成员 B", kind="b", fontsize=9.2)

    box(ax, 40, 30, 29, 12, "DefaultBeanFactory", "查找 · 创建 · 注入 · 作用域调度", kind="a")
    box(ax, 4, 30, 29, 12, "BeanDefinition", "name · 实现类 · 作用域", kind="if", fontsize=9.6)

    box(ax, 3, 8, 27, 13, "Scope（策略接口）", "SingletonScope / PrototypeScope", kind="a", fontsize=10)
    box(ax, 33, 8, 27, 13, "LifecycleManager", "@Init / @Destroy · 逆序销毁", kind="a", fontsize=10)
    box(ax, 63, 8, 34, 13, "BeanEnhancer（增强接缝）", "NoopBeanEnhancer │ JDK 代理（成员 B）", kind="a", fontsize=10)

    arrow(ax, 50, 89, 50, 82.4, "register / start / getBean", offset=(0, 0.3))
    arrow(ax, 26, 70, 20, 62.6, "保存 / 查询定义", offset=(0, 0.2))
    arrow(ax, 61, 70, 56, 62.6, "对外 getBean 经装饰链", offset=(0, 0.2))
    arrow(ax, 76, 56, 69.6, 56, "delegate", style="dashed", color=PENDING, offset=(0, 0.7), fontsize=7.8)

    arrow(ax, 40, 39, 32, 53, "按名称 / 类型命中定义", offset=(0, 0.2))
    arrow(ax, 55, 42.6, 55, 49.4, "implements", style="dashed", color=GREY, offset=(0.2, 0.2), fontsize=7.8)
    arrow(ax, 46, 30, 26, 22.6, "scope.get(name, creator)", offset=(0, 0.2))
    arrow(ax, 57, 30, 50, 22.6, "@Init / @Destroy 逆序", offset=(0, 0.2))
    arrow(ax, 66, 30, 76, 22.6, "创建后增强", offset=(0, 0.2))
    arrow(ax, 13, 30, 13, 49.4, "定义来源", style="dashed", color=GREY, offset=(2.4, 0), fontsize=7.8)

    ax.text(3, 3.4, "图例：实线框 = 成员 A 本次实现；虚线框 = 成员 B 待接入；绿色 = 接口与元数据；灰 = 外部调用方。"
                    "所有子系统只被 MiniApplicationContext 组合，容器内部互不反向依赖。",
            fontsize=8.0, color=GREY, ha="left")

    bad = check_bounds(fig, ax)
    fig.savefig(path, dpi=200, bbox_inches="tight", facecolor="white")
    plt.close(fig)
    return bad


# ----------------------------------------------------------------------
# 图 3：Bean 创建及注入时序图
# ----------------------------------------------------------------------
def figure_sequence(path):
    fig, ax = canvas(13.2, 8.8)

    lanes = [
        (7, "应用"),
        (23, "MiniApplication\nContext"),
        (39, "BeanFactory\n(装饰链)"),
        (55, "Default\nBeanFactory"),
        (69, "Scope"),
        (81, "Lifecycle\nManager"),
        (93, "BeanEnhancer"),
    ]
    top, bottom = 91, 9
    for x, name in lanes:
        ax.add_patch(Rectangle((x - 5.6, top), 11.2, 6.0, facecolor=FILL_A,
                               edgecolor=ACCENT, linewidth=1.1, zorder=2))
        ax.text(x, top + 3.0, name, ha="center", va="center", fontsize=8.4,
                color=INK, fontweight="bold", zorder=3)
        ax.plot([x, x], [bottom, top], linestyle=(0, (4, 4)), color="#9CA3AF",
                linewidth=0.9, zorder=1)

    def msg(y, x1, x2, text, style="solid", color=INK, fontsize=8.4):
        ax.add_patch(FancyArrowPatch((x1, y), (x2, y), arrowstyle="-|>",
                                     mutation_scale=11, linewidth=1.15, color=color,
                                     linestyle="--" if style == "dashed" else "-",
                                     shrinkA=1, shrinkB=1, zorder=3))
        ax.text((x1 + x2) / 2, y + 0.9, text, ha="center", va="bottom",
                fontsize=fontsize, color=color, zorder=4)

    def self_msg(y, x, text, color=ACCENT):
        ax.plot([x, x + 4.0, x + 4.0, x], [y, y, y - 2.4, y - 2.4],
                color=color, linewidth=1.1, zorder=3)
        ax.add_patch(FancyArrowPatch((x + 4.0, y - 2.4), (x + 0.5, y - 2.4),
                                     arrowstyle="-|>", mutation_scale=10,
                                     linewidth=1.1, color=color, zorder=3))
        ax.text(x + 4.8, y - 0.7, text, ha="left", va="center", fontsize=7.9, color=color, zorder=4)

    msg(84, 7, 23, "1. register(名称, 类, 作用域)")
    self_msg(81, 23, "2. 注册表只存定义，不 new 对象")
    msg(74, 7, 23, "3. start()")
    self_msg(71, 23, "4. 组装工厂 + 套装饰器")
    msg(64, 7, 23, "5. getBean(\"venueService\")")
    msg(59, 23, 39, "6. getBean(name)")
    msg(54, 39, 55, "7. 委托（只计数）")
    msg(49, 55, 69, "8. get(name, creator)")
    msg(44, 69, 55, "未命中，回调 creator", style="dashed", color=GREY)
    self_msg(40, 55, "9. 定位构造器、解析依赖")
    self_msg(32, 55, "10. newInstance(args)")
    msg(27, 55, 81, "11. @Init（成功后才登记销毁）")
    msg(21, 55, 93, "12. enhance(target)")
    msg(15, 55, 7, "13. 返回对外对象", style="dashed", color=GREY)

    ax.text(3, 4.6, "说明：第 8 步由作用域策略决定是否复用；singleton 命中缓存时直接返回，跳过 9—12。"
                    "增强发生在 @Init 之后，故拦截器包裹的是已就绪的目标对象；"
                    "容器同时保存目标对象用于 @Destroy。",
            fontsize=7.9, color=GREY, ha="left")

    bad = check_bounds(fig, ax)
    fig.savefig(path, dpi=200, bbox_inches="tight", facecolor="white")
    plt.close(fig)
    return bad


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    print("图 2：")
    figure_structure(os.path.join(here, "图2-框架核心结构模型图.png"))
    print("图 3：")
    figure_sequence(os.path.join(here, "图3-Bean创建及注入时序图.png"))
    print("done:", here)
