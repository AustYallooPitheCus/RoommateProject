// Widgets.java
// 앱 화면에서 여러 번 쓰는 작은 부품들 (11주차)
//   Heart       찜 하트 (누르면 켜고 끔)
//   ScoreRing   궁합 % 동그라미
//   NavBar      아래 탭바 (홈, 친구, 채팅, 게임, 메뉴). 14주차에 찜 칸을 친구로 바꿈 (찜은 친구 탭 안에)
//   MemberRow   목록 한 줄 (아바타, 닉네임, 요약, 궁합, 하트)
//   MemberCard  한 사람 자세히 (랜덤매칭, 프로필 보기)

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class Widgets {

    static void smooth(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    // 클릭하면 run 실행 (JComponent에 손가락 커서까지)
    static void onClick(JComponent c, Runnable run) {
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                run.run();
            }
        });
    }

    static Path2D heartPath(float x, float y, float w) {
        Path2D p = new Path2D.Float();
        float h = w * 0.9f;
        p.moveTo(x + w / 2, y + h);
        p.curveTo(x - w * 0.1f, y + h * 0.55f, x + w * 0.05f, y - h * 0.05f, x + w / 2, y + h * 0.28f);
        p.curveTo(x + w * 0.95f, y - h * 0.05f, x + w * 1.1f, y + h * 0.55f, x + w / 2, y + h);
        p.closePath();
        return p;
    }

    // ===================== 찜 하트 =====================
    public static class Heart extends JComponent {
        private static final long serialVersionUID = 1L;
        private boolean on;

        public Heart(int size, Runnable onToggle) {
            setPreferredSize(new Dimension(size, size));
            setSize(size, size);
            onClick(this, onToggle);
        }

        public void setOn(boolean on) {
            this.on = on;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            float w = Math.min(getWidth(), getHeight()) * 0.8f;
            Path2D p = heartPath((getWidth() - w) / 2, (getHeight() - w * 0.9f) / 2, w);
            if (on) {
                g2.setColor(new Color(0xF06292));
                g2.fill(p);
            } else {
                g2.setColor(new Color(0xF4A6C6));
                g2.setStroke(new BasicStroke(1.8f));
                g2.draw(p);
            }
            g2.dispose();
        }
    }

    // ===================== 궁합 % 동그라미 =====================
    public static class ScoreRing extends JComponent {
        private static final long serialVersionUID = 1L;
        private int score;

        public ScoreRing(int size) {
            setPreferredSize(new Dimension(size, size));
            setSize(size, size);
        }

        public void setScore(int score) {
            this.score = score;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            float s = Math.min(getWidth(), getHeight()), t = s * 0.1f;
            g2.setStroke(new BasicStroke(t, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0xEAE6FA));
            g2.draw(new Arc2D.Float(t / 2, t / 2, s - t, s - t, 0, 360, Arc2D.OPEN));
            g2.setPaint(new GradientPaint(0, 0, UI.PINK, s, s, UI.LAVENDER));
            g2.draw(new Arc2D.Float(t / 2, t / 2, s - t, s - t, 90, -360f * score / 100, Arc2D.OPEN));
            g2.setColor(UI.TEXT);
            g2.setFont(UI.font(Font.BOLD, s * 0.26f));
            String txt = score + "%";
            int w = g2.getFontMetrics().stringWidth(txt);
            g2.drawString(txt, (s - w) / 2, s / 2 + g2.getFontMetrics().getAscent() / 2.6f);
            g2.setFont(UI.font(Font.PLAIN, s * 0.12f));
            g2.setColor(UI.TEXT_SUB);
            int w2 = g2.getFontMetrics().stringWidth("궁합");
            g2.drawString("궁합", (s - w2) / 2, s * 0.32f);
            g2.dispose();
        }
    }

    // ===================== 뒤로 버튼 (화면 왼쪽 위 <) =====================
    public static class BackButton extends JComponent {
        private static final long serialVersionUID = 1L;

        public BackButton(Runnable run) {
            setPreferredSize(new Dimension(32, 32));
            setSize(32, 32);
            setToolTipText("뒤로");
            onClick(this, run);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            g2.setColor(UI.TEXT);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Float();
            p.moveTo(cx + 4, cy - 8);
            p.lineTo(cx - 4, cy);
            p.lineTo(cx + 4, cy + 8);
            g2.draw(p);
            g2.dispose();
        }
    }

    // ===================== 아래 탭바 =====================
    public static class NavBar extends JPanel {
        private static final long serialVersionUID = 1L;
        // 12주차: "뒤로"는 탭이 아니라 동작이라 화면 왼쪽 위(<)로 옮기고, 그 자리에 게임 탭
        // 14주차: 찜 칸 -> 친구 칸 (친구 탭 안에 친구, 찜한 룸메가 같이 나옴)
        public static final String[] KEYS = { "home", "friends", "chat", "game", "menu" };
        private static final String[] NAMES = { "홈", "친구", "채팅", "게임", "메뉴" };
        private String active = "home";
        private boolean chatDot = false; // 새 메시지 표시
        private boolean friendDot = false; // 새 친구 요청 표시

        public NavBar(Consumer<String> onTap) {
            setOpaque(false);
            setPreferredSize(new Dimension(400, 66));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int i = e.getX() * KEYS.length / Math.max(1, getWidth());
                    if (i >= 0 && i < KEYS.length) onTap.accept(KEYS[i]);
                }
            });
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        public void setActive(String key) {
            active = key;
            repaint();
        }

        public void setChatDot(boolean on) {
            chatDot = on;
            repaint();
        }

        public void setFriendDot(boolean on) {
            friendDot = on;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(255, 255, 255, 215));
            g2.fillRect(0, 0, w, h);
            g2.setColor(new Color(0xE6E1F5));
            g2.drawLine(0, 0, w, 0);
            float cell = w / (float) KEYS.length;
            for (int i = 0; i < KEYS.length; i++) {
                boolean on = KEYS[i].equals(active);
                Color c = on ? UI.LAVENDER : new Color(0xA6A1BD);
                float cx = cell * i + cell / 2, cy = 24;
                g2.setColor(c);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                drawIcon(g2, KEYS[i], cx, cy, on);
                g2.setFont(UI.font(on ? Font.BOLD : Font.PLAIN, 10.5f));
                int tw = g2.getFontMetrics().stringWidth(NAMES[i]);
                g2.drawString(NAMES[i], cx - tw / 2f, 52);
                if (KEYS[i].equals("chat") && chatDot || KEYS[i].equals("friends") && friendDot) {
                    g2.setColor(new Color(0xF06292));
                    g2.fillOval((int) cx + 8, (int) cy - 14, 8, 8);
                }
            }
            g2.dispose();
        }

        // 선택된 탭 아이콘 안쪽 색 (선보다 옅은 보라)
        private static final Color FILL = new Color(0xDDD6FE);

        // 선택된 탭이면 모양 안쪽을 옅은 보라로 채우고, 선은 그대로 진한 보라로 위에 그림
        private void fillDraw(Graphics2D g2, java.awt.Shape fillShape, java.awt.Shape line, boolean on) {
            if (on) {
                Color keep = g2.getColor();
                g2.setColor(FILL);
                g2.fill(fillShape);
                g2.setColor(keep);
            }
            g2.draw(line);
        }

        private void fillDraw(Graphics2D g2, java.awt.Shape s, boolean on) {
            fillDraw(g2, s, s, on);
        }

        private void drawIcon(Graphics2D g2, String key, float x, float y, boolean on) {
            switch (key) {
                case "game": { // 주사위
                    fillDraw(g2, new RoundRectangle2D.Float(x - 9, y - 9, 18, 18, 6, 6), on);
                    for (float[] d : new float[][] { { -4, -4 }, { 4, 4 }, { 0, 0 } })
                        g2.fill(new java.awt.geom.Ellipse2D.Float(x + d[0] - 1.7f, y + d[1] - 1.7f, 3.4f, 3.4f));
                    break;
                }
                case "home": {
                    Path2D body = new Path2D.Float(); // 채울 집 모양 (지붕 + 벽)
                    body.moveTo(x, y - 9);
                    body.lineTo(x + 6, y - 3.7f);
                    body.lineTo(x + 6, y + 8);
                    body.lineTo(x - 6, y + 8);
                    body.lineTo(x - 6, y - 3.7f);
                    body.closePath();
                    Path2D p = new Path2D.Float();
                    p.moveTo(x - 9, y - 1);
                    p.lineTo(x, y - 9);
                    p.lineTo(x + 9, y - 1);
                    p.moveTo(x - 6, y - 3);
                    p.lineTo(x - 6, y + 8);
                    p.lineTo(x + 6, y + 8);
                    p.lineTo(x + 6, y - 3);
                    fillDraw(g2, body, p, on);
                    break;
                }
                case "friends": { // 사람 두 명 (뒤에 작은 사람, 앞에 큰 사람). 뒤 사람부터 그려야 앞 사람이 위로 옴
                    java.awt.geom.Ellipse2D back = new java.awt.geom.Ellipse2D.Float(x + 1, y - 9, 8, 8);
                    java.awt.geom.Arc2D backBody = new java.awt.geom.Arc2D.Float(x - 1, y - 1, 13, 14, 0, 180, java.awt.geom.Arc2D.OPEN);
                    java.awt.geom.Arc2D backFill = new java.awt.geom.Arc2D.Float(x - 1, y - 1, 13, 14, 0, 180, java.awt.geom.Arc2D.CHORD);
                    java.awt.geom.Ellipse2D head = new java.awt.geom.Ellipse2D.Float(x - 9, y - 7, 10, 10);
                    java.awt.geom.Arc2D body = new java.awt.geom.Arc2D.Float(x - 12, y + 3, 16, 14, 0, 180, java.awt.geom.Arc2D.CHORD);
                    fillDraw(g2, back, on);
                    fillDraw(g2, backFill, backBody, on);
                    fillDraw(g2, body, on);
                    fillDraw(g2, head, on);
                    break;
                }
                case "chat": {
                    Path2D t = new Path2D.Float();
                    t.moveTo(x - 4, y + 6);
                    t.lineTo(x - 7, y + 10);
                    t.lineTo(x + 1, y + 6);
                    java.awt.geom.Area bubble = new java.awt.geom.Area(new RoundRectangle2D.Float(x - 10, y - 8, 20, 14, 8, 8));
                    Path2D tail = new Path2D.Float(t);
                    tail.closePath();
                    bubble.add(new java.awt.geom.Area(tail));
                    fillDraw(g2, bubble, on); // 말풍선 + 꼬리를 한 모양으로 합쳐서 선도 이어지게
                    break;
                }
                default: { // menu: 줄 세 개라 채울 안쪽이 없어서 뒤에 옅은 보라 네모를 깔아줌
                    if (on) {
                        Color keep = g2.getColor();
                        g2.setColor(FILL);
                        g2.fill(new RoundRectangle2D.Float(x - 13, y - 11, 26, 22, 8, 8));
                        g2.setColor(keep);
                    }
                    for (int k = -1; k <= 1; k++) g2.draw(new java.awt.geom.Line2D.Float(x - 9, y + k * 6, x + 9, y + k * 6));
                }
            }
        }
    }

    // ===================== 목록 한 줄 =====================
    public static class MemberRow extends JPanel {
        private static final long serialVersionUID = 1L;
        public final Member member;
        private final Heart heart;

        public MemberRow(Member m, Runnable onOpen, Runnable onHeart) {
            this.member = m;
            setOpaque(false);
            setLayout(null);
            Dimension d = new Dimension(340, 70);
            setPreferredSize(d);
            setMaximumSize(d);
            setMinimumSize(d);

            Avatar av = new Avatar(m.profile.avatar, 48);
            av.setLocation(10, 11);
            add(av);
            JLabel nick = UI.title(m.nick, 14f);
            nick.setBounds(70, 12, 180, 22);
            add(nick);
            JLabel sum = UI.sub(m.profile.summary3() + " / " + m.profile.mbti);
            sum.setBounds(70, 36, 200, 20);
            add(sum);
            JLabel score = new JLabel(m.score + "%");
            score.setFont(UI.font(Font.BOLD, 15f));
            score.setForeground(UI.LAVENDER);
            score.setHorizontalAlignment(SwingConstants.RIGHT);
            score.setBounds(250, 22, 46, 24);
            add(score);
            heart = new Heart(26, onHeart);
            heart.setLocation(304, 22);
            heart.setOn(m.liked);
            add(heart);
            onClick(this, onOpen);
        }

        public void setLiked(boolean on) {
            member.liked = on;
            heart.setOn(on);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.setColor(new Color(255, 255, 255, 170));
            g2.fill(new RoundRectangle2D.Float(0, 2, getWidth() - 1, getHeight() - 6, 20, 20));
            g2.setColor(new Color(255, 255, 255, 235));
            g2.draw(new RoundRectangle2D.Float(0, 2, getWidth() - 1, getHeight() - 6, 20, 20));
            g2.dispose();
        }
    }

    // ===================== 한 사람 자세히 =====================
    public static class MemberCard extends JPanel {
        private static final long serialVersionUID = 1L;
        // 14주차: 항목마다 상대 / 나를 나란히 놓고 맞으면 초록, 다르면 빨강
        // 칸이 좁아서 비교용 짧은 말을 따로 둠 (항목 이름이 왼쪽에 있으니 "코골이" 같은 말은 뺌)
        private static final String[][] COMPARE = {
            { "아침형", "저녁형" },
            { "비흡연", "냄새 OK", "흡연" },
            { "깔끔", "적당", "자유" },
            { "없음", "가끔", "심함" },
            { "예민", "보통", "무던" },
            { "더위 탐", "추위 탐", "무던" },
        };
        static final Color GOOD = new Color(0x2E9E7A), GOOD_BG = new Color(0xDDF4EA);
        static final Color BAD = new Color(0xD9486A), BAD_BG = new Color(0xFCE3E9);
        private static final int COL_OTHER = 104, COL_ME = 222, COL_W = 100; // 상대, 나 칸
        static final int RESULT_Y = 382; // 맨 아래 궁합 줄 (MBTI 밑에 선 긋고 총 결과)

        private final Avatar avatar = new Avatar(0, 84);
        private final JLabel nick = UI.title("", 20f);
        private final JLabel info = UI.sub("");
        private final ScoreBar bar = new ScoreBar();
        private final JLabel scoreTitle = UI.title("궁합", 14f), scoreText = UI.title("", 18f);
        private final Chip[] other = new Chip[7], mine = new Chip[7];
        private final JLabel hOther = UI.sub("상대"), hMe = UI.sub("나");

        // 둥근 칸에 글자 (배경색은 맞음/다름에 따라)
        static class Chip extends JLabel {
            private static final long serialVersionUID = 1L;
            Color bg;

            Chip() {
                setHorizontalAlignment(CENTER);
                setFont(UI.font(Font.BOLD, 12.5f));
            }

            void set(String text, boolean ok) {
                setText(text);
                setForeground(ok ? GOOD : BAD);
                bg = ok ? GOOD_BG : BAD_BG;
                repaint();
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (bg != null) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    smooth(g2);
                    g2.setColor(bg);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        }

        // 궁합 막대 (궁합 원이랑 같은 분홍 -> 보라)
        static class ScoreBar extends JComponent {
            private static final long serialVersionUID = 1L;
            int score;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                int w = getWidth(), h = getHeight();
                g2.setColor(new Color(0xEAE6FA));
                g2.fillRoundRect(0, 0, w, h, h, h);
                int fw = Math.round(w * Math.max(0, Math.min(100, score)) / 100f);
                if (fw > 0) {
                    g2.setPaint(new GradientPaint(0, 0, UI.PINK, w, 0, UI.LAVENDER));
                    g2.fillRoundRect(0, 0, Math.max(fw, h), h, h, h);
                }
                g2.dispose();
            }
        }

        public MemberCard() {
            setOpaque(false);
            setLayout(null);
            avatar.setLocation(24, 22);
            add(avatar);
            nick.setBounds(122, 30, 176, 28); // 오른쪽 위는 찜 하트 자리 (Screens.Detail에서 올림)
            add(nick);
            info.setBounds(122, 60, 176, 40);
            add(info);
            // 14주차: 궁합은 항목 비교 맨 아래에 총 결과로 (막대 + %)
            scoreTitle.setBounds(26, RESULT_Y, 60, 26);
            add(scoreTitle);
            bar.setBounds(COL_OTHER, RESULT_Y + 8, COL_ME + COL_W - COL_OTHER - 58, 10);
            add(bar);
            scoreText.setHorizontalAlignment(SwingConstants.RIGHT);
            scoreText.setBounds(COL_ME + COL_W - 56, RESULT_Y, 56, 26);
            add(scoreText);
            for (JLabel h : new JLabel[] { hOther, hMe }) {
                h.setFont(UI.font(Font.BOLD, 11.5f));
                h.setHorizontalAlignment(SwingConstants.CENTER);
                add(h);
            }
            hOther.setBounds(COL_OTHER, 126, COL_W, 18);
            hMe.setBounds(COL_ME, 126, COL_W, 18);
            String[] labels = { "생활패턴", "흡연", "청결", "코골이", "잠귀", "냉난방", "MBTI" };
            for (int i = 0; i < 7; i++) {
                int y = 150 + i * 30;
                JLabel l = UI.sub(labels[i]);
                l.setBounds(26, y, 66, 24);
                add(l);
                other[i] = new Chip();
                other[i].setBounds(COL_OTHER, y + 1, COL_W, 22);
                add(other[i]);
                mine[i] = new Chip();
                mine[i].setBounds(COL_ME, y + 1, COL_W, 22);
                add(mine[i]);
            }
        }

        // me가 null이면(내 프로필을 아직 못 받음) 상대 것만, 색 없이
        public void show(String nickName, Profile p, Profile me, int score) {
            avatar.setIndex(p.avatar);
            nick.setText(nickName);
            info.setText("<html>" + p.gradeDept().replace(" / ", "<br>") + "</html>");
            bar.score = score;
            bar.repaint();
            scoreText.setText(score + "%");
            for (JComponent c : new JComponent[] { bar, scoreTitle, scoreText }) c.setVisible(score >= 0);
            boolean cmp = me != null;
            hOther.setVisible(cmp);
            hMe.setVisible(cmp);
            for (int i = 0; i < 6; i++) {
                boolean ok = cmp && Profile.matches(p, me, i);
                other[i].set(COMPARE[i][p.answers[i]], ok);
                if (cmp) mine[i].set(COMPARE[i][me.answers[i]], ok);
                if (!cmp) other[i].bg = null;
                other[i].setForeground(cmp ? other[i].getForeground() : UI.TEXT);
                mine[i].setVisible(cmp);
            }
            // MBTI는 글자마다 따로 색칠 (같은 글자 초록, 다른 글자 빨강)
            if (cmp) {
                StringBuilder a = new StringBuilder("<html>"), b = new StringBuilder("<html>");
                for (int k = 0; k < 4; k++) {
                    boolean ok = p.mbti.charAt(k) == me.mbti.charAt(k);
                    String col = ok ? "#2E9E7A" : "#D9486A";
                    a.append("<font color='").append(col).append("'>").append(p.mbti.charAt(k)).append("</font>");
                    b.append("<font color='").append(col).append("'>").append(me.mbti.charAt(k)).append("</font>");
                }
                other[6].set(a + "</html>", true);
                mine[6].set(b + "</html>", true);
                other[6].bg = mine[6].bg = new Color(0xF1EEFB); // 글자마다 색이 달라서 칸은 연보라
            } else {
                other[6].set(p.mbti, true);
                other[6].bg = null;
                other[6].setForeground(UI.TEXT);
            }
            mine[6].setVisible(cmp);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(255, 255, 255, 175));
            g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 26, 26));
            g2.setColor(new Color(0xEDE9FA));
            g2.drawLine(24, 116, w - 24, 116);
            g2.drawLine(24, RESULT_Y - 14, w - 24, RESULT_Y - 14); // MBTI랑 궁합 사이
            g2.setColor(new Color(255, 255, 255, 235));
            g2.setStroke(new BasicStroke(1.3f));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 2, h - 2, 26, 26));
            g2.dispose();
        }
    }
}
