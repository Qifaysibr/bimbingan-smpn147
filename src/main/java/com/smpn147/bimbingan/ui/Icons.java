package com.smpn147.bimbingan.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/** Ikon garis vektor sederhana, aman dipakai di Swing tanpa library eksternal. */
public final class Icons {

    public enum Type {
        GRID, USERS, LAYERS, USER_CHECK, ACTIVITY, CLIPBOARD, MESSAGE, SHARE,
        NETWORK, FILE, LOGOUT, BELL, SEARCH, CHEVRON_DOWN, CHEVRON_LEFT,
        CHEVRON_RIGHT, PLUS, SAVE, EDIT, TRASH, PLAY, EYE, INFO, CHECK,
        ARROW_LEFT, PRINTER, DOWNLOAD, MINUS, REFRESH, ROTATE, IMAGE,
        TABLE, LOCK, CALENDAR, USER
    }

    private Icons() {
    }

    public static Icon of(Type type, Color color, int size) {
        return new LineIcon(type, color, size);
    }

    private static final class LineIcon implements Icon {

        private final Type type;
        private final Color color;
        private final int size;

        LineIcon(Type type, Color color, int size) {
            this.type = type;
            this.color = color;
            this.size = size;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.translate(x, y);
                g2.scale(size / 24.0, size / 24.0);
                draw(g2);
            } finally {
                g2.dispose();
            }
        }

        private void draw(Graphics2D g) {
            switch (type) {
                case GRID -> {
                    g.drawRoundRect(3, 3, 7, 7, 2, 2);
                    g.drawRoundRect(14, 3, 7, 7, 2, 2);
                    g.drawRoundRect(14, 14, 7, 7, 2, 2);
                    g.drawRoundRect(3, 14, 7, 7, 2, 2);
                }
                case USERS -> {
                    g.drawOval(5, 3, 8, 8);
                    g.drawArc(1, 12, 16, 10, 0, 180);
                    g.drawOval(15, 5, 5, 5);
                    g.drawArc(14, 13, 7, 8, 0, 180);
                }
                case LAYERS -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(12, 2);
                    p.lineTo(22, 7);
                    p.lineTo(12, 12);
                    p.lineTo(2, 7);
                    p.closePath();
                    g.draw(p);
                    g.drawLine(2, 12, 12, 17);
                    g.drawLine(12, 17, 22, 12);
                    g.drawLine(2, 17, 12, 22);
                    g.drawLine(12, 22, 22, 17);
                }
                case USER_CHECK -> {
                    g.drawOval(4, 3, 8, 8);
                    g.drawArc(1, 12, 14, 9, 0, 180);
                    g.drawPolyline(new int[]{15, 17, 21}, new int[]{11, 14, 8}, 3);
                }
                case ACTIVITY -> g.drawPolyline(
                        new int[]{22, 18, 15, 9, 6, 2},
                        new int[]{12, 12, 21, 3, 12, 12}, 6);
                case CLIPBOARD -> {
                    g.drawRoundRect(4, 4, 16, 18, 2, 2);
                    g.drawRoundRect(8, 2, 8, 4, 1, 1);
                }
                case MESSAGE -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(21, 15);
                    p.curveTo(21, 16.1, 20.1, 17, 19, 17);
                    p.lineTo(7, 17);
                    p.lineTo(3, 21);
                    p.lineTo(3, 5);
                    p.curveTo(3, 3.9, 3.9, 3, 5, 3);
                    p.lineTo(19, 3);
                    p.curveTo(20.1, 3, 21, 3.9, 21, 5);
                    p.closePath();
                    g.draw(p);
                }
                case SHARE -> {
                    g.drawOval(15, 2, 6, 6);
                    g.drawOval(3, 9, 6, 6);
                    g.drawOval(15, 16, 6, 6);
                    g.draw(new Line2D.Double(8.6, 10.5, 15.4, 6.5));
                    g.draw(new Line2D.Double(8.6, 13.5, 15.4, 17.5));
                }
                case NETWORK -> {
                    g.drawRoundRect(16, 16, 6, 6, 1, 1);
                    g.drawRoundRect(2, 16, 6, 6, 1, 1);
                    g.drawRoundRect(9, 2, 6, 6, 1, 1);
                    g.drawLine(5, 16, 5, 13);
                    g.drawLine(5, 13, 19, 13);
                    g.drawLine(19, 13, 19, 16);
                    g.drawLine(12, 13, 12, 8);
                }
                case FILE -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(14, 2);
                    p.lineTo(6, 2);
                    p.curveTo(4.9, 2, 4, 2.9, 4, 4);
                    p.lineTo(4, 20);
                    p.curveTo(4, 21.1, 4.9, 22, 6, 22);
                    p.lineTo(18, 22);
                    p.curveTo(19.1, 22, 20, 21.1, 20, 20);
                    p.lineTo(20, 8);
                    p.closePath();
                    g.draw(p);
                    g.drawPolyline(new int[]{14, 14, 20}, new int[]{2, 8, 8}, 3);
                    g.drawLine(16, 13, 8, 13);
                    g.drawLine(16, 17, 8, 17);
                    g.drawLine(10, 9, 8, 9);
                }
                case LOGOUT -> {
                    g.drawPolyline(new int[]{9, 9, 5, 5, 9, 9}, new int[]{21, 21, 21, 3, 3, 3}, 6);
                    g.drawLine(5, 21, 5, 3);
                    g.drawLine(16, 17, 21, 12);
                    g.drawLine(21, 12, 16, 7);
                    g.drawLine(21, 12, 9, 12);
                }
                case BELL -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(18, 8);
                    p.curveTo(18, 4.7, 15.3, 2, 12, 2);
                    p.curveTo(8.7, 2, 6, 4.7, 6, 8);
                    p.curveTo(6, 15, 3, 17, 3, 17);
                    p.lineTo(21, 17);
                    p.curveTo(21, 17, 18, 15, 18, 8);
                    p.closePath();
                    g.draw(p);
                    g.drawArc(9, 18, 6, 4, 180, 180);
                }
                case SEARCH -> {
                    g.drawOval(3, 3, 16, 16);
                    g.draw(new Line2D.Double(16.5, 16.5, 21, 21));
                }
                case CHEVRON_DOWN -> g.drawPolyline(
                        new int[]{6, 12, 18}, new int[]{9, 15, 9}, 3);
                case CHEVRON_LEFT -> g.drawPolyline(
                        new int[]{15, 9, 15}, new int[]{18, 12, 6}, 3);
                case CHEVRON_RIGHT -> g.drawPolyline(
                        new int[]{9, 15, 9}, new int[]{18, 12, 6}, 3);
                case PLUS -> {
                    g.drawLine(12, 5, 12, 19);
                    g.drawLine(5, 12, 19, 12);
                }
                case SAVE -> {
                    g.drawRoundRect(3, 3, 18, 18, 2, 2);
                    g.drawRoundRect(7, 3, 10, 6, 1, 1);
                    g.drawRoundRect(7, 13, 10, 8, 1, 1);
                }
                case EDIT -> {
                    g.drawLine(11, 4, 4, 4);
                    g.drawLine(4, 4, 4, 20);
                    g.drawLine(4, 20, 20, 20);
                    g.drawLine(20, 20, 20, 13);
                    Path2D p = new Path2D.Double();
                    p.moveTo(18.5, 2.5);
                    p.lineTo(21.5, 5.5);
                    p.lineTo(12, 15);
                    p.lineTo(8, 16);
                    p.lineTo(9, 12);
                    p.closePath();
                    g.draw(p);
                }
                case TRASH -> {
                    g.drawPolyline(new int[]{3, 5, 21}, new int[]{6, 6, 6}, 3);
                    g.drawLine(19, 6, 19, 20);
                    g.drawLine(19, 20, 5, 20);
                    g.drawLine(5, 20, 5, 6);
                    g.drawLine(8, 6, 8, 4);
                    g.drawLine(8, 4, 16, 4);
                    g.drawLine(16, 4, 16, 6);
                    g.drawLine(10, 11, 10, 17);
                    g.drawLine(14, 11, 14, 17);
                }
                case PLAY -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(5, 3);
                    p.lineTo(19, 12);
                    p.lineTo(5, 21);
                    p.closePath();
                    g.draw(p);
                }
                case EYE -> {
                    Path2D p = new Path2D.Double();
                    p.moveTo(1, 12);
                    p.curveTo(5, 4, 19, 4, 23, 12);
                    p.curveTo(19, 20, 5, 20, 1, 12);
                    p.closePath();
                    g.draw(p);
                    g.drawOval(9, 9, 6, 6);
                }
                case INFO -> {
                    g.drawOval(2, 2, 20, 20);
                    g.drawLine(12, 11, 12, 16);
                    g.drawLine(12, 8, 12, 8);
                }
                case CHECK -> g.drawPolyline(
                        new int[]{20, 9, 4}, new int[]{6, 17, 12}, 3);
                case ARROW_LEFT -> {
                    g.drawLine(19, 12, 5, 12);
                    g.drawPolyline(new int[]{12, 5, 12}, new int[]{19, 12, 5}, 3);
                }
                case PRINTER -> {
                    g.drawPolyline(new int[]{6, 6, 18, 18}, new int[]{9, 2, 2, 9}, 4);
                    g.drawRoundRect(2, 9, 20, 9, 2, 2);
                    g.drawRoundRect(6, 14, 12, 8, 1, 1);
                }
                case DOWNLOAD -> {
                    g.drawLine(21, 15, 21, 19);
                    g.drawLine(21, 19, 3, 19);
                    g.drawLine(3, 19, 3, 15);
                    g.drawPolyline(new int[]{7, 12, 17}, new int[]{10, 15, 10}, 3);
                    g.drawLine(12, 15, 12, 3);
                }
                case MINUS -> g.drawLine(5, 12, 19, 12);
                case REFRESH -> {
                    g.drawArc(2, 2, 20, 20, 45, 270);
                    g.drawPolyline(new int[]{23, 23, 18}, new int[]{4, 10, 10}, 3);
                    g.drawArc(2, 2, 20, 20, 225, 270);
                    g.drawPolyline(new int[]{1, 1, 6}, new int[]{20, 14, 14}, 3);
                }
                case ROTATE -> {
                    g.drawArc(3, 3, 18, 18, 40, 280);
                    g.drawPolyline(new int[]{1, 7, 1}, new int[]{4, 10, 10}, 3);
                }
                case IMAGE -> {
                    g.drawRoundRect(3, 3, 18, 18, 2, 2);
                    g.drawOval(7, 7, 3, 3);
                    g.drawPolyline(new int[]{21, 16, 5}, new int[]{15, 10, 21}, 3);
                }
                case TABLE -> {
                    g.drawRoundRect(3, 3, 18, 18, 2, 2);
                    g.drawLine(3, 9, 21, 9);
                    g.drawLine(3, 15, 21, 15);
                    g.drawLine(9, 3, 9, 21);
                }
                case LOCK -> {
                    g.drawRoundRect(3, 11, 18, 11, 2, 2);
                    g.drawArc(7, 3, 10, 12, 0, 180);
                }
                case CALENDAR -> {
                    g.drawRoundRect(3, 4, 18, 18, 2, 2);
                    g.drawLine(16, 2, 16, 6);
                    g.drawLine(8, 2, 8, 6);
                    g.drawLine(3, 10, 21, 10);
                }
                case USER -> {
                    g.drawOval(8, 3, 8, 8);
                    g.drawArc(3, 13, 18, 9, 0, 180);
                }
                default -> g.drawOval(4, 4, 16, 16);
            }
        }
    }
}
