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
    private final JLabel stepText = UI.title("", 17f);
    private final JButton skip = UI.soft("다음 게임 (테스트)");
    private final Random random = new Random();
    private final Timer clock;
    private Timer transition;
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
        header("동의하기 게임", "혼자 도전 / 실패하면 처음부터", () -> { if (app != null) app.goBack(); });
        JButton restart = UI.soft("처음부터");
        restart.setFont(UI.font(Font.PLAIN, 11f));
        restart.setBounds(152, 78, 88, 28);
        restart.addActionListener(e -> reset());
        add(restart);
        skip.setFont(UI.font(Font.PLAIN, 11f));
        skip.setBounds(248, 78, 132, 28);
        skip.setToolTipText("테스트용: 현재 단계를 건너뜁니다");
        skip.addActionListener(e -> skipStage());
        add(skip);
        stepText.setBounds(24, 110, 352, 28);
        add(stepText);
        content.setOpaque(false);
        content.setBounds(20, 147, 360, 500);
        add(content);
        clock = new Timer(100, e -> tick());
        reset();
    }

    @Override public void onShow() { reset(); }
    @Override public void onHide() { cancelTimers(); charging = false; flying = false; }

    public void reset() {
        cancelTimers();
        stage = 1;
        resolving = charging = flying = false;
        showStage();
    }

    private void cancelTimers() {
        if (clock != null) clock.stop();
        if (transition != null) transition.stop();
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
        button("동의함", RED, 0, 434, 174, () -> result(true));
        button("동의하지 않음", GREEN, 186, 434, 174, () -> result(false));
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
        if (success && stage == 3) {
            skip.setEnabled(false);
            button("다시 하기", UI.LAVENDER, 70, 302, 220, this::reset);
        } else {
            transition = new Timer(1200, e -> {
                stage = success ? stage + 1 : 1;
                showStage();
            });
            transition.setRepeats(false);
            transition.start();
        }
        content.revalidate();
        content.repaint();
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

