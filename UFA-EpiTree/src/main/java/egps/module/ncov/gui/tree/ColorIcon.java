package egps.module.ncov.gui.tree;


import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;

import javax.swing.Icon;

/**
 * JButton设置icon背景色
 * 用法   Icon icon = new ColorIcon(Color.RED, 50, 50);
 * JButton label = new JButton(icon);
 *
 * @Author: mhl
 */
public class ColorIcon implements Icon {
    private Color color;
    private int width;
    private int height;

    public ColorIcon(Color color, int width, int height) {
        this.color = color;
        this.width = width;
        this.height = height;
    }

    public ColorIcon(Color color) {
        this.color = color;
        this.width = 10;
        this.height = 10;
    }

    public int getIconWidth() {
        return width;
    }

    public int getIconHeight() {
        return height;
    }

    public void paintIcon(Component c, Graphics g, int x, int y) {
        g.setColor(color);
        g.fillRect(x, y, width, height);
    }
    
    /** 添加方法可以重新set color*/
    public void setColor(Color color) {
		this.color = color;
	}
    /** 得到当前的颜色*/
    public Color getColor() {
		return color;
	}

}
