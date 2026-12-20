// InquiryScreens.java
// 문의사항 화면 두 개 (14주차)
//   Ask   회원용. 메뉴 탭 > 문의사항. 위에 글쓰기(최대 1000자), 아래에 내 문의 내역 + 답변
//   Admin 관리자용. admin 계정으로 로그인하면 바로 이 화면. 문의를 눌러서 답변
// 서버와 주고받는 형식은 InquiryHandler 맨 위 주석에 있음

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

public class InquiryScreens {

    static final int W = AppFrame.W;
    static final int MAX = 1000;

    // 문의 하나 (서버의 /INQ_ITEM 한 줄)
    static class Item {
        final int no;
        final String id, nick, text, answer; // answer는 없으면 null
        final long time, answerTime;
        final String info; // 관리자 목록에만: "김민준 / 980314 / 남 / 2271301 / 한성대학교" (회원 목록이면 null)

        Item(String data) {
            String[] p = data.split(",", -1);
            no = Integer.parseInt(p[0]);
            id = p[1];
            nick = p[2];
            time = Long.parseLong(p[3]);
            answerTime = Long.parseLong(p[4]);
            text = URLDecoder.decode(p[5], StandardCharsets.UTF_8);
            answer = p[6].equals("-") ? null : URLDecoder.decode(p[6], StandardCharsets.UTF_8);
            info = p.length >= 12 ? p[7] + " / " + p[8] + " / " + (p[9].equals("M") ? "남" : "여") + " / " + p[10] + " / " + p[11] : null;
        }
    }

    static String when(long t) {
        return new SimpleDateFormat("yyyy.MM.dd HH:mm").format(new Date(t));
    }

    static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    // 1000자 넘게는 아예 안 써지게
    static void limit(JTextArea ta) {
        ((AbstractDocument) ta.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int off, String s, AttributeSet a) throws BadLocationException {
                replace(fb, off, 0, s, a);
            }

            @Override
            public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a) throws BadLocationException {
                if (s == null) s = "";
                int room = MAX - (fb.getDocument().getLength() - len);
                if (room <= 0) return;
                if (s.length() > room) s = s.substring(0, room); // 붙여넣기가 길면 앞에서부터 들어갈 만큼만
                super.replace(fb, off, len, s, a);
            }
        });
    }

    // 글자 수가 바뀔 때마다 run
    static void onChange(JTextArea ta, Runnable run) {
        ta.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { run.run(); }
            public void removeUpdate(DocumentEvent e) { run.run(); }
            public void changedUpdate(DocumentEvent e) { run.run(); }
        });
    }

    static JTextArea writeArea() {
        JTextArea ta = new JTextArea();
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setFont(UI.font(Font.PLAIN, 13f));
        ta.setForeground(UI.TEXT);
        ta.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        limit(ta);
        return ta;
    }

    // 읽기 전용 글 (줄바꿈 되는 JLabel 대신)
    static JTextArea readArea(String text, int width) {
        JTextArea ta = new JTextArea(text);
        ta.setEditable(false);
        ta.setFocusable(false);
        ta.setOpaque(false);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setFont(UI.font(Font.PLAIN, 13f));
        ta.setForeground(UI.TEXT);
        ta.setBorder(BorderFactory.createEmptyBorder());
        ta.setSize(width, Short.MAX_VALUE); // 폭을 먼저 정해야 줄 수에 맞는 높이가 나옴
        ta.setSize(width, ta.getPreferredSize().height);
        return ta;
    }

    // 문의 카드: 위에 머리줄(시간 또는 보낸 사람) + 상태, 문의 내용, 답변이 있으면 연보라 칸
    static class Card extends UI.GlassPanel {
        private static final long serialVersionUID = 1L;

        Card(int w, String head, Item it, Runnable click) {
            super(18);
            int inner = w - 32;
            JLabel h = UI.sub(head);
            h.setFont(UI.font(Font.PLAIN, 11.5f));
            h.setBounds(16, 12, inner - 70, 18);
            add(h);
            JLabel st = UI.title(it.answer != null ? "답변 완료" : "답변 대기", 11.5f);
            st.setForeground(it.answer != null ? new Color(0x3FAE98) : UI.ERROR);
            st.setHorizontalAlignment(SwingConstants.RIGHT);
            st.setBounds(16 + inner - 70, 12, 70, 18);
            add(st);
            int y = 36;
            if (it.info != null) { // 관리자 화면: 회원 정보 한 줄
                JLabel inf = UI.title(it.info, 12f);
                inf.setForeground(UI.LAVENDER);
                inf.setBounds(16, y - 2, inner, 18);
                add(inf);
                y += 22;
            }
            JTextArea q = readArea(it.text, inner);
            q.setLocation(16, y);
            add(q);
            y += q.getHeight() + 10;
            List<JComponent> clickable = new ArrayList<>(List.of(this, q));
            if (it.answer != null) {
                JPanel box = new JPanel(null) {
                    private static final long serialVersionUID = 1L;

                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        Widgets.smooth(g2);
                        g2.setColor(new Color(0xEEEAFF));
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                        g2.dispose();
                    }
                };
                box.setOpaque(false);
                JLabel al = UI.title("답변", 12f);
                al.setForeground(UI.LAVENDER);
                al.setBounds(12, 8, 40, 18);
                box.add(al);
                JLabel at = UI.sub(when(it.answerTime));
                at.setFont(UI.font(Font.PLAIN, 11f));
                at.setBounds(50, 8, 140, 18);
                box.add(at);
                JTextArea a = readArea(it.answer, inner - 24);
                a.setLocation(12, 30);
                box.add(a);
                box.setBounds(16, y, inner, a.getHeight() + 40);
                add(box);
                y += box.getHeight() + 10;
                clickable.add(box);
                clickable.add(a);
            }
            y += 6;
            Dimension d = new Dimension(w, y);
            setPreferredSize(d);
            setMaximumSize(d);
            setMinimumSize(d); // 안 넣으면 BoxLayout이 폭을 반으로 줄여버림
            if (click != null) for (JComponent c : clickable) Widgets.onClick(c, click);
        }
    }

    // ===================== 회원: 문의하기 + 내 문의 내역 =====================
    public static class Ask extends AppFrame.Screen {
        private static final long serialVersionUID = 1L;
        private final AppFrame app;
        private final JTextArea input = writeArea();
        private final JLabel count = UI.sub("0 / " + MAX);
        private final JButton sendBtn = UI.pill("보내기", UI.LAVENDER, Color.WHITE);
        private final Screens.RowList list = new Screens.RowList();
        private final List<Item> pending = new ArrayList<>();

        public Ask(AppFrame app) {
            super("menu");
            this.app = app;
            header("문의사항", null, app::goBack);

            JLabel guide = UI.sub("궁금한 점, 불편한 점을 적어 주시면 답변 드릴게요");
            guide.setBounds(36, 82, W - 72, 18);
            add(guide);
            JScrollPane sp = new JScrollPane(input, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            sp.setBounds(36, 106, W - 72, 120);
            add(sp);
            count.setFont(UI.font(Font.PLAIN, 11.5f));
            count.setBounds(40, 238, 120, 20);
            add(count);
            sendBtn.setBounds(W - 36 - 84, 234, 84, 32);
            add(sendBtn);
            UI.card(this, 20, 70, W - 40, 212);
            onChange(input, () -> {
                int n = input.getDocument().getLength();
                count.setText(n + " / " + MAX);
                count.setForeground(n >= MAX ? UI.ERROR : UI.TEXT_SUB);
            });
            sendBtn.addActionListener(e -> send());

            JLabel mine = UI.title("내 문의 내역", 14f);
            mine.setBounds(28, 298, 200, 22);
            add(mine);
            list.scroll.setBounds(16, 326, W - 32, AppFrame.SCREEN_H - 326 - 8);
            add(list.scroll);
        }

        private void send() {
            String t = input.getText().strip();
            if (t.isEmpty()) {
                app.toast("문의 내용을 적어 주세요");
                return;
            }
            sendBtn.setEnabled(false);
            app.send("/INQ_SEND " + enc(t));
        }

        // /INQ_OK
        void sent() {
            input.setText("");
            sendBtn.setEnabled(true);
            app.toast("문의를 보냈어요. 답변이 달리면 여기서 볼 수 있어요");
        }

        void failed() {
            sendBtn.setEnabled(true);
        }

        void begin() {
            pending.clear();
        }

        void item(Item it) {
            pending.add(it);
        }

        void end() {
            list.clear();
            if (pending.isEmpty()) list.empty("아직 보낸 문의가 없어요");
            for (int i = pending.size() - 1; i >= 0; i--) { // 최근 것부터
                Item it = pending.get(i);
                list.add(new Card(W - 48, when(it.time), it, null));
            }
            list.done();
        }

        @Override
        public void onShow() {
            sendBtn.setEnabled(true);
            app.send("/INQ_MY");
        }
    }

    // ===================== 관리자: 문의 관리 =====================
    public static class Admin extends AppFrame.Screen {
        private static final long serialVersionUID = 1L;
        private final AppFrame app;
        private final JLabel summary = UI.sub(" ");
        private final Screens.RowList list = new Screens.RowList();
        private final List<Item> pending = new ArrayList<>();

        public Admin(AppFrame app) {
            super("menu");
            this.app = app;
            header("문의 관리", null);
            summary.setBounds(24, 54, 300, 20);
            add(summary);
            JButton out = UI.soft("로그아웃");
            out.setBounds(W - 24 - 84, 24, 84, 30);
            out.addActionListener(e -> {
                int r = JOptionPane.showConfirmDialog(app, "로그아웃할까요?", "로그아웃", JOptionPane.YES_NO_OPTION);
                if (r == JOptionPane.YES_OPTION) app.logout();
            });
            add(out);
            int top = 86;
            list.scroll.setBounds(16, top, W - 32, AppFrame.SCREEN_H + AppFrame.NAV_H - top - 8);
            add(list.scroll);
        }

        void begin() {
            pending.clear();
        }

        void item(Item it) {
            pending.add(it);
        }

        // 답변 안 한 것(오래된 것부터) 먼저, 그다음 답변한 것(최근 것부터)
        void end() {
            list.clear();
            int wait = 0;
            for (Item it : pending) if (it.answer == null) wait++;
            summary.setText("전체 " + pending.size() + "개 / 답변 대기 " + wait + "개 (눌러서 답변)");
            if (pending.isEmpty()) list.empty("아직 들어온 문의가 없어요");
            for (Item it : pending) if (it.answer == null) addCard(it);
            for (int i = pending.size() - 1; i >= 0; i--) if (pending.get(i).answer != null) addCard(pending.get(i));
            list.done();
        }

        private void addCard(Item it) {
            String who = (it.nick.equals("-") ? "" : it.nick + " ") + "(" + it.id + ")";
            list.add(new Card(W - 48, "#" + it.no + "  " + who + " / " + when(it.time), it, () -> answer(it)));
        }

        // 답변 쓰는 창. 이미 답변한 문의면 원래 답변을 띄워서 고칠 수 있게
        private void answer(Item it) {
            JPanel p = new JPanel(null);
            int top = it.info != null ? 26 : 0;
            p.setPreferredSize(new Dimension(340, 330 + top));
            if (it.info != null) {
                JLabel inf = UI.title(it.info, 12.5f);
                inf.setForeground(UI.LAVENDER);
                inf.setBounds(0, 0, 340, 20);
                p.add(inf);
            }
            JLabel ql = UI.title("문의 내용", 12.5f);
            ql.setBounds(0, top, 200, 20);
            p.add(ql);
            JTextArea q = readArea(it.text, 316);
            q.setOpaque(true);
            q.setBackground(new Color(0xF6F4FB));
            q.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            q.setCaretPosition(0);
            JScrollPane qs = new JScrollPane(q, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            qs.setBounds(0, top + 24, 340, 110);
            p.add(qs);
            JLabel al = UI.title("답변", 12.5f);
            al.setBounds(0, top + 146, 200, 20);
            p.add(al);
            JTextArea a = writeArea();
            if (it.answer != null) a.setText(it.answer);
            JScrollPane as = new JScrollPane(a, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            as.setBounds(0, top + 170, 340, 136);
            p.add(as);
            JLabel c = UI.sub(a.getDocument().getLength() + " / " + MAX);
            c.setFont(UI.font(Font.PLAIN, 11.5f));
            c.setHorizontalAlignment(SwingConstants.RIGHT);
            c.setBounds(200, top + 310, 140, 18);
            p.add(c);
            onChange(a, () -> c.setText(a.getDocument().getLength() + " / " + MAX));
            String title = "#" + it.no + " " + (it.nick.equals("-") ? it.id : it.nick) + "님 문의에 " + (it.answer == null ? "답변" : "답변 고치기");
            int r = JOptionPane.showConfirmDialog(app, p, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return;
            String t = a.getText().strip();
            if (t.isEmpty()) {
                app.toast("답변 내용을 적어 주세요");
                return;
            }
            app.send("/INQ_ANSWER " + it.no + " " + enc(t));
        }

        @Override
        public void onShow() {
            app.send("/INQ_ALL");
        }
    }
}
