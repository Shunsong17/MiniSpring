# -*- coding: utf-8 -*-
"""Generate the integrated AOP sequence diagram. Requires Pillow."""
from pathlib import Path
import math
from PIL import Image, ImageDraw, ImageFont

WIDTH, HEIGHT = 2520, 2780
FONT_PATH = "C:/Windows/Fonts/simhei.ttf"
INK, BLUE, RED = "#243247", "#245A86", "#AA3A35"
X = [175, 610, 1045, 1480, 1915, 2350]
NAMES = ["调用方", "JDK 接口代理", "MethodInvocation", "LogInterceptor",
         "TimerInterceptor", "真实业务目标"]


def font(size):
    return ImageFont.truetype(FONT_PATH, size)


def center(draw, xy, text, size=26, fill=INK, white=False):
    f = font(size)
    box = draw.textbbox((0, 0), text, font=f)
    left = xy[0] - (box[2]-box[0])/2
    top = xy[1] - (box[3]-box[1])/2 - box[1]
    if white:
        draw.rectangle((left-8, top+box[1]-3, left+box[2]+8,
                        top+box[3]+4), fill="white")
    draw.text((left, top), text, font=f, fill=fill)


def arrow(draw, start, end, color, dashed=False):
    if dashed:
        dx, dy = end[0]-start[0], end[1]-start[1]
        distance = math.hypot(dx, dy)
        for p in range(0, int(distance)-12, 20):
            q = min(p+11, distance-12)
            draw.line((start[0]+dx*p/distance, start[1]+dy*p/distance,
                       start[0]+dx*q/distance, start[1]+dy*q/distance),
                      fill=color, width=3)
    else:
        draw.line((*start, *end), fill=color, width=3)
    direction = 1 if end[0] > start[0] else -1
    draw.polygon((end, (end[0]-direction*17,end[1]-8),
                  (end[0]-direction*17,end[1]+8)), fill=color)


def panel(draw, top, exceptional=False):
    color = RED if exceptional else BLUE
    draw.text((70, top), "异常路径" if exceptional else "正常路径",
              font=font(38), fill=color)
    for x, name in zip(X, NAMES):
        draw.rounded_rectangle((x-165, top+70, x+165, top+145),
                               radius=10, fill="#EFF4F9", outline="#BBC9D7", width=2)
        center(draw, (x, top+107), name, size=28)
        for y in range(top+148, top+1030, 21):
            draw.line((x,y,x,y+11), fill="#C3CDD8", width=2)
    steps = [
        (0,1,"borrow(request)",False),
        (1,2,"新建本次调用上下文",False),
        (2,3,"invoke · log-enter",False),
        (3,2,"proceed()",False),
        (2,4,"invoke · timer-start",False),
        (4,2,"proceed()",False),
        (2,5,"反射执行目标一次",False),
        (5,2,"抛出反射包装异常" if exceptional else "返回 BorrowRecord",True),
        (2,4,"解包后抛原异常" if exceptional else "返回业务结果",True),
        (4,3,"finally · timer-end / 耗时",True),
        (3,1,"finally · log-exit",True),
        (1,0,"抛同一个业务异常" if exceptional else "返回同一个业务结果",True),
    ]
    for k,(a,b,label,returning) in enumerate(steps):
        y = top+215+k*70
        arrow(draw,(X[a],y),(X[b],y),color,returning)
        center(draw,((X[a]+X[b])/2,y-21),label,size=27,white=True)
    note = ("InvocationTargetException 在调用上下文解包，两层 finally 均执行"
            if exceptional else
            "完整测试轨迹  log-enter → timer-start → target → timer-end → log-exit")
    center(draw,(WIDTH/2,top+1075),note,size=29,fill=color)
    center(draw,(WIDTH/2,top+1125),
           "退出箭头合并表示经 MethodInvocation 的嵌套返回，精确调用见 FIGURE-4.md",
           size=23,fill="#637184")


def main():
    image = Image.new("RGB",(WIDTH,HEIGHT),"white")
    draw = ImageDraw.Draw(image)
    center(draw,(WIDTH/2,80),"图 4  AOP 与业务调用时序",size=55)
    center(draw,(WIDTH/2,163),
           "目标注入和初始化 → JDK 接口代理 → 缓存最终对外对象 → 用户调用",
           size=33,fill=BLUE)
    panel(draw,245)
    draw.line((65,1430,WIDTH-65,1430),fill="#D8E1E9",width=2)
    panel(draw,1485,True)
    center(draw,(WIDTH/2,2695),
           "getBean 统计位于获取入口，业务调用不增加获取次数。",
           size=28,fill="#637184")
    center(draw,(WIDTH/2,2740),
           "未标记方法、自调用和 Object 方法不进入监控链。",
           size=28,fill="#637184")
    output = Path(__file__).with_name("figure4-aop-sequence.png")
    image.save(output,dpi=(180,180))
    print(output.name)


if __name__ == "__main__":
    main()
