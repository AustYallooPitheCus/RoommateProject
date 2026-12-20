import java.awt.*;
import java.awt.event.*;
import java.util.Random;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** 혼자 하는 약관 퍼즐. 서버 상태와 분리하고 화면을 나가면 진행을 초기화한다. */
public class AgreeScreen extends AppFrame.Screen {
    private static final long serialVersionUID = 1L;
    private static final Color GREEN = new Color(0x16734D), RED = new Color(0xB73549);
    private final JPanel content = new JPanel(null);
    private final AppFrame app;
    private final JLabel stepText = UI.title("", 17f);
    private final JButton skip = UI.soft("다음 게임 (테스트)");
    private final Random random = new Random();
    private final Timer clock;
    private Timer transition;
    private Confetti confetti;   // 다 통과했을 때 꽃가루 (14주차)
    private final JLabel[] reels = new JLabel[3];
    private final JButton[] stops = new JButton[3];
    private final int[] positions = new int[3];
    private final boolean[] stopped = new boolean[3];
    private final int[] agreeCounts = {4, 3, 2};
    private int stage;
    private boolean resolving, charging, flying;
    private long chargeStart, flightStart;
    private double shotSeconds;
    private JLabel golfHint;
    private GolfCanvas golf;

    public AgreeScreen(AppFrame app) {
        super("game");
        this.app = app;
        // 14주차: 설명 글, [처음부터] [다음 게임 (테스트)] 버튼은 뺌 (skip은 화면에 안 붙이고 상태 표시용으로만 남음)
        header("동의하기 게임", null, () -> { if (app != null) app.goBack(); });
        stepText.setBounds(24, 70, 352, 28);
        add(stepText);
        content.setOpaque(false);
        content.setBounds(20, 107, 360, 540);
        add(content);
        clock = new Timer(100, e -> tick());
        reset();
    }

    @Override public void onShow() { reset(); Sound.startBgm("bgm_agree"); } // 동의하기 게임 배경음 (14주차)
    @Override public void onHide() { // 게임 탭으로 나가면 배경음, 빵빠레 둘 다 끔
        cancelTimers();
        charging = false;
        flying = false;
        Sound.stopBgm("bgm_agree");
        Sound.stop("fanfare");
    }

    public void reset() {
        cancelTimers();
        stage = 1;
        resolving = charging = flying = false;
        showStage();
    }

    private void cancelTimers() {
        if (clock != null) clock.stop();
        if (transition != null) transition.stop();
        if (confetti != null) confetti.timer.stop();
    }

    private JLabel label(String text, int y, float size) {
        JLabel l = UI.title(text, size);
        l.setHorizontalAlignment(SwingConstants.CENTER);
        // 큰 결과 글씨도 실제 폰트 높이만큼 공간을 확보한다.
        int height = Math.max(30, l.getFontMetrics(l.getFont()).getHeight() + 12);
        l.setBounds(0, y, 360, height);
        content.add(l);
        return l;
    }

    private JButton button(String text, Color color, int x, int y, int w, Runnable action) {
        JButton b = UI.pill(text, color, Color.WHITE);
        b.setBounds(x, y, w, 48);
        b.addActionListener(e -> action.run());
        content.add(b);
        return b;
    }

    private void skipStage() {
        cancelTimers();
        charging = flying = false;
        resolving = false;
        if (stage < 3) {
            stage++;
            showStage();
        } else {
            result(true);
        }
    }

    private void showStage() {
        content.removeAll();
        resolving = charging = flying = false;
        shotSeconds = 0; // 새 판마다 골프 기록 지움
        skip.setText(stage < 3 ? "다음 게임 (테스트)" : "완료 (테스트)");
        skip.setEnabled(true);
        stepText.setText(stage == 1 ? "01 / 색깔에 속지 마세요" : stage == 2 ? "02 / 동의하기 슬롯" : "03 / 동의하기 골프");
        if (stage == 1) terms();
        else if (stage == 2) slots();
        else golf();
        content.revalidate();
        content.repaint();
    }

    private void terms() {
        label("이용약관", 0, 22f);
        JTextArea text = new JTextArea(
            "제1조 목적\n이 약관은 동의하기 게임을 즐기기 위한 약속입니다.\n\n" +
            "제2조 선택\n버튼의 색보다 적힌 내용을 잘 읽어 주세요.\n\n" +
            "제3조 도전\n세 가지 시험을 모두 통과하면 동의가 완료됩니다.\n\n" +
            "제4조 실패\n동의하지 않으면 첫 번째 시험부터 다시 시작합니다.\n\n" +
            "제5조 슬롯\n세 칸 모두 동의를 선택해야 합니다.\n\n" +
            "제6조 골프\n힘을 모았다가 알맞은 순간에 놓아 주세요.\n\n" +
            "제7조 안내\n이 약관은 게임 속 가상의 약관입니다.\n실제 개인정보 제공이나 서비스 가입에 동의하지 않습니다.\n\n" +
            "끝까지 읽어 주셔서 감사합니다.");
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(UI.font(Font.PLAIN, 14f));
        text.setForeground(UI.TEXT);
        text.setBorder(new EmptyBorder(16, 16, 16, 16));
        text.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(text, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBounds(0, 43, 360, 333);
        content.add(scroll);
        label("이용약관에 동의하시겠습니까?", 389, 15f);
        // 14주차: 위치, 색을 매번 랜덤으로 (외워서 누르지 말고 글자를 읽어야 통과)
        boolean agreeLeft = random.nextBoolean();
        boolean agreeRed = random.nextBoolean();
        Color agreeColor = agreeRed ? RED : GREEN, disagreeColor = agreeRed ? GREEN : RED;
        button("동의함", agreeColor, agreeLeft ? 0 : 186, 434, 174, () -> result(true));
        button("동의하지 않음", disagreeColor, agreeLeft ? 186 : 0, 434, 174, () -> result(false));
    }

    private boolean isAgree(int reel) { return positions[reel] < agreeCounts[reel]; }

    private void slots() {
        label("동의 / 동의 / 동의를 맞춰 주세요", 8, 17f);
        label("각 슬롯의 정지 버튼을 눌러요", 43, 13f);
        for (int i = 0; i < 3; i++) {
            final int index = i;
            stopped[i] = false;
            positions[i] = random.nextInt(10);
            reels[i] = new JLabel("", SwingConstants.CENTER);
            reels[i].setOpaque(true);
            reels[i].setBackground(Color.WHITE);
            reels[i].setFont(UI.font(Font.BOLD, 20f));
            reels[i].setBorder(BorderFactory.createLineBorder(UI.LAVENDER_SOFT, 2));
            reels[i].setBounds(i * 122, 126, 116, 118);
            content.add(reels[i]);
            stops[i] = button("정지", UI.LAVENDER, i * 122, 268, 116, () -> stopReel(index));
            JLabel count = new JLabel("동의 " + agreeCounts[i] + " / 비동의 " + (10 - agreeCounts[i]), SwingConstants.CENTER);
            count.setFont(UI.font(Font.PLAIN, 12f));
            count.setForeground(UI.TEXT);
            count.setBounds(i * 122, 328, 116, 24);
            content.add(count);
            updateReel(i);
        }
        label("세 칸 모두 멈추면 결과가 나와요", 399, 13f);
        clock.setDelay(150);
        clock.start();
    }

    private void updateReel(int i) {
        reels[i].setText(isAgree(i) ? "동의" : "비동의");
        reels[i].setForeground(isAgree(i) ? GREEN : RED);
    }

    private void stopReel(int i) {
        if (resolving || stopped[i]) return;
        stopped[i] = true;
        stops[i].setEnabled(false);
        stops[i].setText("정지됨");
        if (stopped[0] && stopped[1] && stopped[2]) {
            clock.stop();
            result(isAgree(0) && isAgree(1) && isAgree(2));
        }
    }

    // monotonic clock: 시스템 시각 변경과 관계없이 누른 시간을 판정한다.
    private double heldSeconds() { return (System.nanoTime() - chargeStart) / 1_000_000_000.0; }
    static boolean golfSuccess(double seconds) { return seconds >= 5.0 && seconds <= 6.0; }

    private void golf() {
        label("길게 눌렀다가 놓아 주세요", 0, 18f);
        label("5~6초 사이에 놓으면 골인!", 34, 14f);
        golf = new GolfCanvas();
        golf.setBounds(0, 84, 360, 210);
        content.add(golf);
        golfHint = label("타이밍은 감으로 맞춰 보세요", 326, 15f);
        JButton hold = UI.pill("동의하기 · 길게 누르기", UI.LAVENDER, Color.WHITE);
        hold.setBounds(20, 401, 320, 56);
        hold.setToolTipText("마우스 또는 스페이스바로 누르고 있다가 놓으세요");
        content.add(hold);
        // ButtonModel은 마우스와 키보드의 누름/놓음을 같은 경로로 처리한다.
        hold.getModel().addChangeListener(e -> {
            if (resolving || flying) return;
            if (hold.getModel().isPressed() && hold.getModel().isArmed()) {
                if (!charging) {
                    charging = true;
                    chargeStart = System.nanoTime();
                    clock.setDelay(16);
                    clock.start();
                    golfHint.setText("힘을 모으는 중… 놓으면 발사!");
                }
            } else if (charging) {
                charging = false;
                shotSeconds = heldSeconds();
                flying = true;
                flightStart = System.nanoTime();
                hold.setEnabled(false);
                golfHint.setText("공이 날아갑니다!");
            }
        });
        hold.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) {
                if (charging) {
                    charging = false;
                    clock.stop();
                    golfHint.setText("다시 눌러 주세요");
                    hold.getModel().setPressed(false);
                }
            }
        });
    }

    private void tick() {
        if (stage == 2) {
            for (int i = 0; i < 3; i++) if (!stopped[i]) {
                positions[i] = (positions[i] + 1) % 10;
                updateReel(i);
            }
        } else if (stage == 3) {
            golf.repaint();
            if (flying && (System.nanoTime() - flightStart) >= 1_200_000_000L) {
                flying = false;
                clock.stop();
                result(golfSuccess(shotSeconds));
            }
        }
    }

    private void result(boolean success) {
        if (resolving) return;
        resolving = true;
        clock.stop();
        content.removeAll();
        JLabel verdict = label(success ? "동의" : "비동의", 155, 48f);
        verdict.setForeground(success ? GREEN : RED);
        label(success ? (stage == 3 ? "모든 약관에 동의했어요!" : "다음 약관으로 넘어갑니다") : "처음부터 다시 도전해요", 222, 17f);
        boolean golfShot = stage == 3 && shotSeconds > 0; // 14주차: 골프는 성공, 실패 상관없이 내가 누른 시간을 보여줌 (테스트 건너뛰기면 기록 없음)
        if (golfShot) {
            JLabel rec = label(String.format("내 기록 %.2f초", shotSeconds), 262, 20f);
            rec.setForeground(success ? GREEN : RED);
        }
        if (success && stage == 3) { // "동의"를 잠깐 보여주고 축하 화면으로
            skip.setEnabled(false);
            transition = new Timer(golfShot ? 2000 : 1200, e -> finish()); // 기록 읽을 시간
            transition.setRepeats(false);
            transition.start();
        } else {
            transition = new Timer(golfShot ? 2400 : 1200, e -> { // 골프 기록이 있으면 조금 더 오래 보여줌
                stage = success ? stage + 1 : 1;
                showStage();
            });
            transition.setRepeats(false);
            transition.start();
        }
        content.revalidate();
        content.repaint();
    }

    // 3단계까지 다 통과했을 때 축하 화면 (14주차)
    private void finish() {
        content.removeAll();
        stepText.setText("완료 / 모든 약관 통과");
        JLabel title = label("동의에 성공했습니다!", 120, 26f);
        title.setForeground(GREEN);
        label("축하해요! 세 가지 약관을 전부 통과했어요", 182, 15f);
        if (shotSeconds > 0) {
            JLabel rec = label(String.format("골프 기록 %.2f초", shotSeconds), 240, 14f);
            rec.setForeground(GREEN);
        }
        JLabel sub = label("이제 룸메와 같이 살 준비 끝", 208, 13f);
        sub.setForeground(UI.TEXT_SUB);
        button("완료", UI.LAVENDER, 70, 290, 220, () -> { if (app != null) app.goBack(); else reset(); }); // 게임 탭으로
        confetti = new Confetti();
        confetti.setBounds(0, 0, 360, 500);
        content.add(confetti); // 마지막에 넣어서 글자, 버튼 뒤에 그려짐
        confetti.timer.start();
        Sound.play("fanfare"); // 다 통과하면 빵빠레
        content.revalidate();
        content.repaint();
    }

    // 위에서 떨어지는 꽃가루. 2.5초 동안
    private class Confetti extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Color[] colors = { GREEN, RED, UI.LAVENDER, new Color(0xF2B33D), new Color(0x4A90D9) };
        private final double[][] bits = new double[70][]; // x, 떨어지기 시작하는 시각(초), 속도, 흔들림, 색, 크기
        private final long start = System.nanoTime();
        final Timer timer;

        Confetti() {
            setOpaque(false);
            for (int i = 0; i < bits.length; i++) {
                bits[i] = new double[] { random.nextDouble() * 360, random.nextDouble() * 0.9, 220 + random.nextDouble() * 160,
                        random.nextDouble() * Math.PI * 2, random.nextInt(colors.length), 5 + random.nextDouble() * 5 };
            }
            timer = new Timer(16, e -> {
                repaint();
                if ((System.nanoTime() - start) / 1e9 > 2.6) ((Timer) e.getSource()).stop();
            });
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            double t = (System.nanoTime() - start) / 1e9;
            if (t > 2.6) return;
            Graphics2D g2 = (Graphics2D) g.create();
            Widgets.smooth(g2);
            for (double[] b : bits) {
                double life = t - b[1];
                if (life < 0) continue;
                double y = -10 + life * b[2];
                double x = b[0] + Math.sin(life * 4 + b[3]) * 14;
                if (y > 500) continue;
                Color c = colors[(int) b[4]];
                int alpha = t > 2.0 ? (int) (255 * Math.max(0, (2.6 - t) / 0.6)) : 255; // 끝날 때 흐려짐
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha));
                g2.rotate(life * 5 + b[3], x, y);
                g2.fill(new java.awt.geom.Rectangle2D.Double(x - b[5] / 2, y - b[5] / 4, b[5], b[5] / 2));
                g2.rotate(-(life * 5 + b[3]), x, y);
            }
            g2.dispose();
        }
    }

    private class GolfCanvas extends JPanel {
        private static final long serialVersionUID = 1L;
        GolfCanvas() { setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Widgets.smooth(g2);
            g2.setColor(new Color(0xE5F4EA));
            g2.fillRoundRect(0, 0, 360, 210, 24, 24);
            g2.setColor(new Color(0x6EA477));
            g2.fillRoundRect(14, 157, 332, 20, 12, 12);
            g2.setColor(UI.TEXT);
            g2.fillOval(267, 155, 26, 10);
            g2.setStroke(new BasicStroke(3));
            g2.drawLine(287, 155, 287, 62);
            g2.setColor(RED);
            g2.fillPolygon(new int[]{288, 316, 288}, new int[]{62, 76, 90}, 3);
            double t = flying ? Math.min(1, (System.nanoTime() - flightStart) / 1_200_000_000.0) : 0;
            double target = golfSuccess(shotSeconds) ? 280 : shotSeconds < 5 ? 65 + 195 * Math.max(0, shotSeconds) / 5 : 330;
            int x = (int) (65 + (target - 65) * t);
            int y = (int) (151 - Math.sin(Math.PI * t) * 85);
            g2.setColor(new Color(0x827486));
            double swing = flying ? Math.min(1, t * 5) : charging ? -0.6 : 0;
            g2.rotate(swing, 35, 90);
            g2.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(35, 90, 45, 147);
            g2.drawLine(45, 147, 59, 147);
            g2.rotate(-swing, 35, 90);
            if (!(flying && golfSuccess(shotSeconds) && t > 0.94)) {
                g2.setColor(Color.WHITE);
                g2.fillOval(x - 7, y - 7, 14, 14);
                g2.setColor(UI.TEXT);
                g2.drawOval(x - 7, y - 7, 14, 14);
            }
            g2.dispose();
        }
    }

    /** 서버 없이 퍼즐만 확인하는 로컬 실행 진입점. */
    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            UI.setup();
            JFrame frame = new JFrame("동의하기 게임 ver1");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JPanel root = new UI.GradientPanel();
            root.setPreferredSize(new Dimension(AppFrame.W, AppFrame.SCREEN_H));
            AgreeScreen screen = new AgreeScreen(null);
            root.add(screen);
            frame.setContentPane(root);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            screen.onShow();
        });
    }
}

