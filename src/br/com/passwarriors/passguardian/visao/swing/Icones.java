package br.com.passwarriors.passguardian.visao.swing;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

import javax.swing.Icon;

/**
 * Ícones vetoriais desenhados com Java2D.
 *
 * <p>A interface não depende de bibliotecas externas de ícones. Todos os
 * desenhos usam uma grade de 24 por 24 pixels e são escalados sem perda.</p>
 */
public final class Icones {

    private static final int GRADE = 24;

    private Icones() {
    }

    public static Icon escudo(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            Path2D escudo = new Path2D.Double();
            escudo.moveTo(12, 2.5);
            escudo.lineTo(20.5, 5.8);
            escudo.lineTo(19.5, 14.5);
            escudo.curveTo(18.5, 18.8, 15.5, 21.2, 12, 22.5);
            escudo.curveTo(8.5, 21.2, 5.5, 18.8, 4.5, 14.5);
            escudo.lineTo(3.5, 5.8);
            escudo.closePath();
            g.draw(escudo);

            g.drawRoundRect(9, 11, 6, 5, 2, 2);
            g.drawArc(10, 8, 4, 6, 0, 180);
        });
    }

    public static Icon escudoPreenchido(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            Path2D escudo = new Path2D.Double();
            escudo.moveTo(12, 2);
            escudo.lineTo(21, 5.5);
            escudo.lineTo(20, 14.7);
            escudo.curveTo(19, 19.2, 15.7, 21.7, 12, 23);
            escudo.curveTo(8.3, 21.7, 5, 19.2, 4, 14.7);
            escudo.lineTo(3, 5.5);
            escudo.closePath();
            g.fill(escudo);

            g.setColor(Color.WHITE);
            g.fillRoundRect(9, 11, 6, 5, 2, 2);
            g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g.drawArc(10, 8, 4, 6, 0, 180);
        });
    }

    public static Icon lupa(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawOval(4, 4, 11, 11);
            g.drawLine(14, 14, 20, 20);
        });
    }

    public static Icon mais(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawLine(12, 5, 12, 19);
            g.drawLine(5, 12, 19, 12);
        });
    }

    public static Icon olhoAberto(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            Path2D olho = new Path2D.Double();
            olho.moveTo(2, 12);
            olho.curveTo(4.8, 6.8, 8.2, 5, 12, 5);
            olho.curveTo(15.8, 5, 19.2, 6.8, 22, 12);
            olho.curveTo(19.2, 17.2, 15.8, 19, 12, 19);
            olho.curveTo(8.2, 19, 4.8, 17.2, 2, 12);
            olho.closePath();
            g.draw(olho);
            g.fillOval(9, 9, 6, 6);
        });
    }

    public static Icon olhoFechado(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            Path2D olho = new Path2D.Double();
            olho.moveTo(2, 10);
            olho.curveTo(4.8, 15.2, 8.2, 17, 12, 17);
            olho.curveTo(15.8, 17, 19.2, 15.2, 22, 10);
            g.draw(olho);
            g.drawLine(4, 4, 20, 20);
        });
    }

    public static Icon copiar(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawRoundRect(8, 8, 12, 12, 2, 2);
            Path2D tras = new Path2D.Double();
            tras.moveTo(16, 5);
            tras.lineTo(5, 5);
            tras.lineTo(5, 16);
            g.draw(tras);
        });
    }

    public static Icon editar(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            Path2D lapis = new Path2D.Double();
            lapis.moveTo(4, 20);
            lapis.lineTo(5, 15);
            lapis.lineTo(15.5, 4.5);
            lapis.lineTo(19.5, 8.5);
            lapis.lineTo(9, 19);
            lapis.closePath();
            g.draw(lapis);
            g.drawLine(14, 6, 18, 10);
        });
    }

    public static Icon lixeira(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawLine(4, 7, 20, 7);
            g.drawLine(9, 7, 9, 4);
            g.drawLine(15, 7, 15, 4);
            g.drawLine(9, 4, 15, 4);
            Path2D corpo = new Path2D.Double();
            corpo.moveTo(6, 7);
            corpo.lineTo(7, 20);
            corpo.lineTo(17, 20);
            corpo.lineTo(18, 7);
            g.draw(corpo);
            g.drawLine(10, 11, 10, 17);
            g.drawLine(14, 11, 14, 17);
        });
    }

    public static Icon chave(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawOval(3, 3, 8, 8);
            g.drawLine(10, 10, 20, 20);
            g.drawLine(16, 16, 18, 14);
            g.drawLine(19, 19, 21, 17);
        });
    }

    public static Icon aviso(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            Path2D triangulo = new Path2D.Double();
            triangulo.moveTo(12, 3);
            triangulo.lineTo(22, 20.5);
            triangulo.lineTo(2, 20.5);
            triangulo.closePath();
            g.draw(triangulo);
            g.drawLine(12, 9, 12, 14);
            g.fillOval(11, 16, 2, 2);
        });
    }

    public static Icon check(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawLine(4, 12, 9, 17);
            g.drawLine(9, 17, 20, 6);
        });
    }

    public static Icon cadeado(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawRoundRect(5, 10, 14, 10, 3, 3);
            g.drawArc(8, 3, 8, 12, 0, 180);
            g.fillOval(11, 14, 2, 2);
            g.drawLine(12, 16, 12, 18);
        });
    }

    public static Icon seta(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawLine(9, 5, 16, 12);
            g.drawLine(16, 12, 9, 19);
        });
    }

    public static Icon sair(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            Path2D porta = new Path2D.Double();
            porta.moveTo(10, 4);
            porta.lineTo(4, 4);
            porta.lineTo(4, 20);
            porta.lineTo(10, 20);
            g.draw(porta);
            g.drawLine(9, 12, 20, 12);
            g.drawLine(16, 8, 20, 12);
            g.drawLine(16, 16, 20, 12);
        });
    }

    public static Icon info(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawOval(3, 3, 18, 18);
            g.drawLine(12, 10, 12, 17);
            g.fillOval(11, 7, 2, 2);
        });
    }

    public static Icon xis(int tamanho, Color cor) {
        return new Desenho(tamanho, cor, g -> {
            g.drawLine(6, 6, 18, 18);
            g.drawLine(18, 6, 6, 18);
        });
    }

    private interface Traco {

        void desenhar(Graphics2D g);
    }

    private static final class Desenho implements Icon {

        private final int tamanho;
        private final Color cor;
        private final Traco traco;

        private Desenho(int tamanho, Color cor, Traco traco) {
            this.tamanho = tamanho;
            this.cor = cor;
            this.traco = traco;
        }

        @Override
        public int getIconWidth() {
            return tamanho;
        }

        @Override
        public int getIconHeight() {
            return tamanho;
        }

        @Override
        public void paintIcon(Component componente, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.scale(tamanho / (double) GRADE, tamanho / (double) GRADE);
            g2.setColor(cor);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            traco.desenhar(g2);
            g2.dispose();
        }
    }
}
