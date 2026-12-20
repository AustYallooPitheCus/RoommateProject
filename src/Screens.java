// Screens.java
// 룸메 찾기 쪽 화면들 (11주차, 프로토타입 영상 순서대로)
//   Browse   홈. 같은 성별 회원 전체 (궁합 높은 순) + 검색, 상세 필터
//            (처음엔 홈 카드 + 랜덤매칭이 따로 있었는데 빼고 홈에서 바로 둘러보게 바꿈)
//   Detail   한 사람 프로필 자세히
//   Friends  친구 탭 (14주차, 원래 Likes 찜 탭). 받은 요청, 친구, 보낸 요청, 찜한 룸메
//   Menu     환경설정 화면 (14주차): 내 프로필 카드(누르면 수정), 미니게임 매칭, 문의사항, 로그아웃

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class Screens {

    static final int W = AppFrame.W;

    // 세로로 줄을 쌓는 스크롤 목록 (둘러보기, 찜, 채팅 목록에서 같이 씀)
    static class RowList {
        final JPanel box = new JPanel();
        final JScrollPane scroll;

        RowList() {
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
            box.setOpaque(false);
            JPanel holder = new JPanel(new java.awt.BorderLayout()); // 줄이 적어도 위에서부터 쌓이게
            holder.setOpaque(false);
            holder.add(box, java.awt.BorderLayout.NORTH);
            scroll = new JScrollPane(holder, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            UI.clear(scroll);
            scroll.getVerticalScrollBar().setUnitIncrement(18);
        }

        void clear() {
            box.removeAll();
        }

        void add(JComponent c) {
            c.setAlignmentX(Component.CENTER_ALIGNMENT);
            box.add(c);
            box.add(Box.createVerticalStrut(6));
        }

        void empty(String msg) {
            JLabel l = UI.sub(msg);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            l.setPreferredSize(new Dimension(W - 60, 120));
            l.setMaximumSize(new Dimension(W - 60, 120));
            add(l);
        }

        void done() {
            box.revalidate();
            box.repaint();
        }
    }

    // ===================== 홈 = 룸메 둘러보기 =====================
    // 같은 성별 회원 전체를 궁합 높은 순으로. 검색 + 상세 필터 (거르는 건 화면에서만)
    // 필터는 프로필 설정에서 고르는 선택지를 전부 그대로 고를 수 있음
    //   한 항목 안에서 여러 개 고르면 "그중 하나라도", 항목끼리는 "전부 만족"
    //   학년, 학과는 비공개로 해둔 사람도 있어서 [비공개] 칸을 따로 둠
    public static class Browse extends AppFrame.Screen {
        private static final long serialVersionUID = 1L;

        // 필터 항목 하나 (학년, 학과, 설문 6개, MBTI 글자 4쌍)
        static class Filter {
            final String title; // null이면 제목 없이 바로 앞 항목 밑에 붙음 (MBTI 두 번째 줄부터)
            final String[] labels;
            final java.util.function.ToIntFunction<Profile> value; // 이 사람이 몇 번 칸인지
            final JToggleButton[] chips;

            Filter(String title, String[] labels, java.util.function.ToIntFunction<Profile> value) {
                this.title = title;
                this.labels = labels;
                this.value = value;
                chips = new JToggleButton[labels.length];
            }

            int selectedCount() {
                int n = 0;
                for (JToggleButton c : chips) if (c.isSelected()) n++;
                return n;
            }

            boolean pass(Profile p) {
                if (selectedCount() == 0) return true; // 아무것도 안 골랐으면 전부 통과
                int v = value.applyAsInt(p);
                return v >= 0 && v < chips.length && chips[v].isSelected();
            }
        }

        private final AppFrame app;
        private final Avatar myAvatar = new Avatar(0, 46);
        private final JLabel hello = UI.title("", 20f);
        private final JTextField search = new JTextField();
        private final JButton filterBtn, reset;
        private final JLabel summary = UI.sub("");
        private final RowList list = new RowList();
        private final JPanel sheet;
        private final JButton sheetClose;
        private final ArrayList<Filter> filters = new ArrayList<>();
        private List<Member> all = new ArrayList<>();
        private final ArrayList<Widgets.MemberRow> rows = new ArrayList<>();

        public Browse(AppFrame app) {
            super("home");
            this.app = app;
            myAvatar.setLocation(22, 18);
            add(myAvatar);
            hello.setBounds(80, 18, 290, 28);
            add(hello);
            JLabel sub = UI.sub("궁합 높은 순으로 보여줘요. 누르면 프로필이 나와요");
            sub.setBounds(80, 44, 300, 20);
            add(sub);

            search.putClientProperty("JTextField.placeholderText", "닉네임 검색");
            search.putClientProperty("JTextField.showClearButton", true);
            search.setBounds(20, 80, W - 100, 38);
            add(search);
            filterBtn = UI.pill("", UI.LAVENDER, Color.WHITE); // 14주차: 글자 대신 깔때기 아이콘 (켜진 필터 수만 옆에)
            filterBtn.setIcon(new FunnelIcon(18, Color.WHITE));
            filterBtn.setIconTextGap(3);
            filterBtn.setToolTipText("필터");
            filterBtn.setMargin(new Insets(0, 0, 0, 0));
            filterBtn.setBounds(W - 72, 80, 52, 38);
            add(filterBtn);
            filterBtn.addActionListener(e -> showSheet(!sheetVisible()));

            summary.setBounds(24, 124, W - 140, 22);
            add(summary);
            reset = UI.soft("필터 초기화");
            reset.setFont(UI.font(Font.BOLD, 11f));
            reset.setMargin(new Insets(0, 0, 0, 0));
            reset.setBounds(W - 110, 122, 90, 26);
            add(reset);
            reset.addActionListener(e -> clearFilters());

            list.scroll.setBounds(10, 152, W - 20, AppFrame.SCREEN_H - 158);
            add(list.scroll);

            // ---- 필터 항목 ----
            String[] grades = Arrays.copyOf(Profile.GRADES, Profile.GRADES.length + 1);
            grades[grades.length - 1] = "비공개";
            filters.add(new Filter("학년", grades, p -> p.grade < 0 ? Profile.GRADES.length : p.grade));
            String[] depts = Arrays.copyOf(Profile.DEPTS, Profile.DEPTS.length + 1);
            depts[depts.length - 1] = "비공개";
            filters.add(new Filter("학과", depts, p -> p.dept < 0 ? Profile.DEPTS.length : p.dept));
            for (int q = 0; q < 6; q++) {
                final int qq = q;
                filters.add(new Filter(Profile.QUESTIONS[q], Profile.OPTIONS[q], p -> p.answers[qq]));
            }
            String[][] letters = { { "E", "I" }, { "S", "N" }, { "T", "F" }, { "J", "P" } };
            for (int k = 0; k < 4; k++) {
                final int kk = k;
                filters.add(new Filter(k == 0 ? "MBTI" : null, letters[k],
                        p -> p.mbti.charAt(kk) == letters[kk][0].charAt(0) ? 0 : 1));
            }

            // ---- 필터 창 (목록 위에 덮어서 보여줌) ----
            sheet = new UI.GlassPanel(22) {
                private static final long serialVersionUID = 1L;

                @Override
                protected void paintComponent(java.awt.Graphics g) {
                    g.setColor(new Color(0xFBF9FF)); // 뒤 목록이 비치지 않게 바탕을 먼저 칠함
                    ((java.awt.Graphics2D) g).setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                            java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 4, 22, 22);
                    super.paintComponent(g);
                }
            };
            int sw = W - 24, sh = AppFrame.SCREEN_H - 132;
            sheet.setBounds(12, 124, sw, sh);
            JPanel inner = new JPanel(null);
            inner.setOpaque(false);
            int y = 14, x0 = 18, iw = sw - 18 - 28;
            for (Filter f : filters) {
                if (f.title != null) {
                    JLabel t = UI.title(f.title, 13f);
                    t.setBounds(x0, y, iw, 20);
                    inner.add(t);
                    y += 24;
                }
                for (int i = 0; i < f.labels.length; i++) {
                    f.chips[i] = chip(f.labels[i]);
                    f.chips[i].addActionListener(e -> rebuild());
                }
                if (f.title != null && !f.title.equals("MBTI")) {
                    y = flow(inner, f.chips, x0, iw, y) + 16;
                    continue;
                }
                // MBTI는 E/I, S/N, T/F, J/P 네 쌍을 한 줄에
                int k = filters.indexOf(f) - (filters.size() - 4);
                int pw = (iw - 3 * 12) / 4;
                for (int j = 0; j < 2; j++) {
                    f.chips[j].setBounds(x0 + k * (pw + 12) + j * (pw / 2), y, pw / 2, 30);
                    inner.add(f.chips[j]);
                }
                if (k == 3) y += 46;
            }
            inner.setPreferredSize(new Dimension(sw - 12, y + 6));
            JScrollPane sp = new JScrollPane(inner, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            UI.clear(sp);
            sp.getVerticalScrollBar().setUnitIncrement(18);
            sp.setBounds(4, 6, sw - 10, sh - 74);
            sheet.add(sp);
            JButton sheetReset = UI.soft("초기화");
            sheetReset.setBounds(16, sh - 60, 96, 42);
            sheet.add(sheetReset);
            sheetReset.addActionListener(e -> clearFilters());
            sheetClose = UI.pill("", UI.LAVENDER, Color.WHITE);
            sheetClose.setBounds(120, sh - 60, sw - 136, 42);
            sheet.add(sheetClose);
            sheetClose.addActionListener(e -> showSheet(false));
            sheet.setVisible(false);
            add(sheet);
            setComponentZOrder(sheet, 0);

            search.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) {
                    rebuild();
                }

                public void removeUpdate(DocumentEvent e) {
                    rebuild();
                }

                public void changedUpdate(DocumentEvent e) {
                    rebuild();
                }
            });
            rebuild();
        }

        private static JToggleButton chip(String text) {
            JToggleButton b = new JToggleButton(text);
            b.setFont(UI.font(Font.PLAIN, 12f));
            b.putClientProperty("JButton.buttonType", "roundRect");
            b.setFocusPainted(false);
            b.setMargin(new Insets(0, 4, 0, 4));
            return b;
        }

        // 글자 길이에 맞춰 왼쪽부터 놓고 줄이 넘치면 다음 줄로 (SetupScreen이랑 같은 방식)
        private static int flow(JPanel p, JToggleButton[] bs, int x0, int w, int y) {
            java.awt.FontMetrics fm = bs[0].getFontMetrics(bs[0].getFont());
            int x = x0;
            for (JToggleButton b : bs) {
                int bw = fm.stringWidth(b.getText()) + 28;
                if (x + bw > x0 + w) {
                    x = x0;
                    y += 38;
                }
                b.setBounds(x, y, bw, 30);
                p.add(b);
                x += bw + 6;
            }
            return y + 30;
        }

        private boolean sheetVisible() {
            return sheet.isVisible();
        }

        private void showSheet(boolean on) {
            sheet.setVisible(on);
            summary.setVisible(!on);
            reset.setVisible(!on && activeCount() > 0);
            repaint();
        }

        private int activeCount() {
            int n = 0;
            for (Filter f : filters) if (f.selectedCount() > 0) n++;
            return n;
        }

        private void clearFilters() {
            for (Filter f : filters) for (JToggleButton c : f.chips) c.setSelected(false);
            rebuild();
        }

        // 내 프로필 바뀌면 위쪽 인사도 바꿈
        public void refresh() {
            if (app.me == null) return;
            myAvatar.setIndex(app.me.avatar);
            hello.setText("안녕, " + app.myNick + "님");
        }

        @Override
        public void onShow() {
            refresh();
            app.send("/BROWSE");
        }

        @Override
        public void onHide() {
            showSheet(false);
        }

        public void setList(List<Member> ms) {
            all = ms;
            rebuild();
        }

        private void rebuild() {
            list.clear();
            rows.clear();
            String q = search.getText().trim();
            for (Member m : all) {
                if (!q.isEmpty() && !m.nick.contains(q)) continue;
                boolean ok = true;
                for (Filter f : filters) if (!f.pass(m.profile)) ok = false;
                if (!ok) continue;
                Widgets.MemberRow r = new Widgets.MemberRow(m, () -> app.detail.open(m.nick),
                        () -> app.send("/LIKE " + m.nick + " " + (m.liked ? 0 : 1)));
                rows.add(r);
                list.add(r);
            }
            if (rows.isEmpty()) list.empty(all.isEmpty() ? "아직 다른 회원이 없어요" : "조건에 맞는 회원이 없어요");
            list.done();

            int n = activeCount();
            filterBtn.setText(n > 0 ? String.valueOf(n) : "");
            summary.setText(n > 0 ? "필터 " + n + "개 적용 중 / " + rows.size() + "명" : "전체 " + rows.size() + "명");
            reset.setVisible(!sheet.isVisible() && n > 0);
            sheetClose.setText(rows.size() + "명 보기");
        }

        public void liked(String nick, boolean on) {
            for (Widgets.MemberRow r : rows) if (r.member.nick.equals(nick)) r.setLiked(on);
        }
    }

    // ===================== 프로필 자세히 =====================
    public static class Detail extends AppFrame.Screen {
        private static final long serialVersionUID = 1L;
        private final AppFrame app;
        private final Widgets.MemberCard card = new Widgets.MemberCard();
        private final Widgets.Heart heart;
        private final JLabel status = UI.sub("");
        private final JButton friendBtn = UI.soft("친구 추가");
        private Member m;

        public Detail(AppFrame app) {
            super("home");
            this.app = app;
            header("프로필", null, app::goBack);
            status.setBounds(48, 54, 300, 20);
            add(status);
            card.setBounds(20, 96, W - 40, 424); // 14주차: 맨 아래 궁합 줄만큼 길어짐
            add(card);
            heart = new Widgets.Heart(30, () -> {
                if (m != null) app.send("/LIKE " + m.nick + " " + (m.liked ? 0 : 1));
            });
            heart.setLocation(W - 74, 125); // 14주차: 이름 칸 오른쪽 위 (궁합은 카드 맨 아래 줄로)
            add(heart);
            setComponentZOrder(heart, 0);
            // 14주차 친구 버튼 (지금 상태에 따라 글자와 하는 일이 바뀜)
            friendBtn.setBounds(20, 538, 120, 46);
            add(friendBtn);
            friendBtn.addActionListener(e -> friendAction());
            friendBtn.setMargin(new Insets(0, 0, 0, 0));
            friendBtn.setIconTextGap(5);
            JButton message = UI.pill("메시지 보내기", UI.LAVENDER, Color.WHITE);
            message.setIcon(new LetterPlaneIcon(24)); // 14주차: 하트 편지 + 종이비행기
            message.setIconTextGap(7);
            message.setBounds(148, 538, W - 168, 46);
            add(message);
            message.addActionListener(e -> {
                if (m != null) app.dm.open(m.nick, m.profile.avatar);
            });
        }

        // 목록에서 누르면 서버에 최신 정보 요청 -> /USER_INFO 오면 show
        public void open(String nick) {
            m = null;
            card.setVisible(false);
            heart.setVisible(false);
            friendBtn.setVisible(false);
            status.setText("불러오는 중...");
            app.send("/USER " + nick);
            app.go("detail", true);
        }

        public void show(Member m) {
            this.m = m;
            card.show(m.nick, m.profile, app.me, m.score); // 14주차: 내 답이랑 나란히 비교
            card.setVisible(true);
            heart.setOn(m.liked);
            heart.setVisible(true);
            String[] texts = { "친구 추가", "요청 취소", "요청 수락", "친구 끊기" };
            friendBtn.setText(texts[Math.max(0, Math.min(3, m.friend))]);
            // 14주차 아이콘: 친구 추가, 수락은 +, 요청 취소는 빨간 X, 친구 끊기는 빨간 -
            int mark = m.friend == Member.SENT ? FriendAddIcon.CANCEL : m.friend == Member.FRIEND ? FriendAddIcon.REMOVE : FriendAddIcon.ADD;
            friendBtn.setIcon(new FriendAddIcon(22, mark));
            friendBtn.setVisible(true);
            String fs = m.friend == Member.FRIEND ? "친구예요" : m.friend == Member.RECEIVED ? "나한테 친구 요청을 보냈어요" : "";
            status.setText(m.school.isEmpty() ? fs : m.school + (fs.isEmpty() ? "" : " / " + fs)); // 14주차: 학교도
        }

        private void friendAction() {
            if (m == null) return;
            switch (m.friend) {
                case Member.NONE: app.send("/FRIEND_REQ " + m.nick); break;
                case Member.SENT: app.send("/FRIEND_CANCEL " + m.nick); break;
                case Member.RECEIVED: app.send("/FRIEND_ACCEPT " + m.nick); break;
                default: {
                    int r = JOptionPane.showConfirmDialog(app, m.nick + "님과 친구를 끊을까요?", "친구 끊기", JOptionPane.YES_NO_OPTION);
                    if (r == JOptionPane.YES_OPTION) app.send("/FRIEND_DEL " + m.nick);
                }
            }
        }

        // 친구 상태가 바뀌었으면 보고 있는 프로필을 다시 받아옴
        public void reload(String nick) {
            if (m != null && m.nick.equals(nick) && "detail".equals(app.current())) app.send("/USER " + nick);
        }

        public void liked(String nick, boolean on) {
            if (m != null && m.nick.equals(nick)) {
                m.liked = on;
                heart.setOn(on);
            }
        }
    }

    // ===================== 친구 탭 (14주차, 원래 찜 탭) =====================
    // 위에서부터 요청받은 친구, 친구, 요청 보낸 친구, 찜한 친구
    // 한 칸에 5명 이상이면 제목 줄을 눌러서 접고 펼 수 있음 (처음엔 펼쳐져 있음)
    // 친구는 요청을 상대가 수락해야 되고, 찜은 나 혼자 누르는 것. 친구이면서 찜한 사람은 친구 칸에만 (하트가 켜져 있음)
    public static class Friends extends AppFrame.Screen {
        private static final long serialVersionUID = 1L;
        private final AppFrame app;
        private final RowList list = new RowList();
        private List<Member> friends = new ArrayList<>(), recv = new ArrayList<>(), sent = new ArrayList<>(),
                liked = new ArrayList<>();
        private static final int FOLD_MIN = 5;                          // 이 인원부터 접기/펼치기
        private final java.util.Set<String> folded = new java.util.HashSet<>(); // 접어 둔 칸 제목
        public Friends(AppFrame app) {
            super("friends");
            this.app = app;
            header("친구", "친구 추가는 프로필에서 해요. 상대가 수락하면 친구");
            list.scroll.setBounds(10, 88, W - 20, AppFrame.SCREEN_H - 96);
            add(list.scroll);
        }

        @Override
        public void onShow() {
            reload();
        }

        void reload() {
            app.send("/FRIENDS");
            app.send("/LIKES");
        }

        public void setFriends(List<Member> ms) {
            friends = ms;
            rebuild();
        }

        public void setReceived(List<Member> ms) {
            recv = ms;
            rebuild();
        }

        public int received() {
            return recv.size();
        }

        public void setSent(List<Member> ms) {
            sent = ms;
            rebuild();
        }

        public void setLikes(List<Member> ms) {
            liked = ms;
            rebuild();
        }

        private void rebuild() {
            list.clear();
            if (!recv.isEmpty() && section("요청받은 친구", recv.size())) {
                for (Member m : recv) {
                    list.add(new ActionRow(m, "친구 요청을 보냈어요", () -> app.detail.open(m.nick),
                            "거절", () -> app.send("/FRIEND_DECLINE " + m.nick),
                            "수락", () -> app.send("/FRIEND_ACCEPT " + m.nick)));
                }
            }
            if (section("친구", friends.size())) for (Member m : friends) list.add(memberRow(m));
            if (friends.isEmpty()) note("아직 친구가 없어요. 프로필에서 [친구 추가]를 눌러 봐요");
            if (!sent.isEmpty() && section("요청 보낸 친구", sent.size())) {
                for (Member m : sent) {
                    list.add(new ActionRow(m, "수락을 기다리는 중", () -> app.detail.open(m.nick),
                            null, null, "취소", () -> app.send("/FRIEND_CANCEL " + m.nick)));
                }
            }
            ArrayList<Member> onlyLiked = new ArrayList<>();
            for (Member m : liked) if (m.friend != Member.FRIEND) onlyLiked.add(m);
            if (section("찜한 친구", onlyLiked.size())) for (Member m : onlyLiked) list.add(memberRow(m));
            if (onlyLiked.isEmpty()) note("하트를 누른 사람이 여기 모여요");
            list.done();
        }

        private Widgets.MemberRow memberRow(Member m) {
            return new Widgets.MemberRow(m, () -> app.detail.open(m.nick),
                    () -> app.send("/LIKE " + m.nick + " " + (m.liked ? 0 : 1)));
        }

        // 칸 제목 줄. 5명 이상이면 오른쪽에 [접기]/[펼치기]가 붙고 줄을 누르면 바뀜
        // 돌려주는 값: 그 칸 사람들을 보여줄지 (접혀 있으면 false)
        private boolean section(String title, int n) {
            boolean foldable = n >= FOLD_MIN;
            boolean open = !foldable || !folded.contains(title);
            JPanel row = new JPanel(null);
            row.setOpaque(false);
            Dimension d = new Dimension(340, 34);
            row.setPreferredSize(d);
            row.setMaximumSize(d);
            JLabel l = UI.title(title + "  " + n, 14f);
            l.setBounds(6, 8, 240, 24);
            row.add(l);
            if (foldable) {
                JLabel t = new JLabel(open ? "접기 ▲" : "펼치기 ▼");
                t.setFont(UI.font(Font.BOLD, 11.5f));
                t.setForeground(UI.LAVENDER);
                t.setHorizontalAlignment(SwingConstants.RIGHT);
                t.setBounds(240, 8, 94, 24);
                row.add(t);
                Widgets.onClick(row, () -> {
                    if (!folded.remove(title)) folded.add(title);
                    rebuild();
                });
            }
            list.add(row);
            return open;
        }

        private void note(String msg) {
            JLabel l = UI.sub(msg);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            Dimension d = new Dimension(340, 44);
            l.setPreferredSize(d);
            l.setMaximumSize(d);
            list.add(l);
        }

        // 하트를 켜고 끄면 친구 칸, 찜 칸이 바뀌니까 다시 받아옴
        public void liked(String nick, boolean on) {
            if ("friends".equals(app.current())) app.send("/LIKES");
        }
    }

    // 요청 한 줄: 프로필 + 글 + 버튼 1~2개 (받은 요청 [거절][수락], 보낸 요청 [취소])
    static class ActionRow extends JPanel {
        private static final long serialVersionUID = 1L;

        ActionRow(Member m, String text, Runnable onOpen, String b1, Runnable r1, String b2, Runnable r2) {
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
            nick.setBounds(70, 12, 140, 22);
            add(nick);
            JLabel sub = UI.sub(text);
            sub.setBounds(70, 36, 150, 20);
            add(sub);
            int x = 340 - 12;
            for (Object[] b : new Object[][] { { b2, r2, true }, { b1, r1, false } }) {
                if (b[0] == null) continue;
                JButton btn = (boolean) b[2] ? UI.pill((String) b[0], UI.LAVENDER, Color.WHITE) : UI.soft((String) b[0]);
                btn.setFont(UI.font(Font.BOLD, 12f));
                btn.setMargin(new Insets(0, 0, 0, 0));
                x -= 56;
                btn.setBounds(x, 20, 52, 30);
                x -= 4;
                Runnable r = (Runnable) b[1];
                btn.addActionListener(e -> r.run());
                add(btn);
            }
            Widgets.onClick(this, onOpen);
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(255, 255, 255, 170));
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 2, getWidth() - 1, getHeight() - 6, 20, 20));
            g2.setColor(new Color(255, 255, 255, 235));
            g2.draw(new java.awt.geom.RoundRectangle2D.Float(0, 2, getWidth() - 1, getHeight() - 6, 20, 20));
            g2.dispose();
        }
    }

    // ===================== 게임 탭 (12주차) =====================
    // 게임 고르는 곳. 미니게임은 이 탭에서만 함 (윷놀이를 누르면 윷놀이 화면으로)
    public static class Games extends AppFrame.Screen {
        private static final long serialVersionUID = 1L;

        public Games(AppFrame app) {
            super("game");
            header("미니게임", "같이 놀면서 룸메랑 친해져요");
            String[][] games = {
                { "yut", "도파민 윷놀이", "4명 / 랜덤 매칭, 친구 초대", "지금 가능" },
                { "halli", "죽음의 피흘리기 할리갈리", "2~4명 / 체력제, 내는 척 3번", "지금 가능" },
                { "agree", "동의하기 게임", "혼자 / 색깔 트릭, 슬롯, 골프", "지금 가능" },
            };
            for (int i = 0; i < games.length; i++) {
                final String[] gm = games[i];
                Runnable click = () -> app.go(gm[0], true);
                GameCard c = new GameCard(gm[0], gm[1], gm[2], gm[3], click);
                c.setBounds(20, 88 + i * 104, W - 40, 94);
                add(c);
            }
        }
    }

    // 게임 카드 한 장 (왼쪽에 그림, 오른쪽에 이름과 설명, 오른쪽 위에 오픈 예정 표시)
    static class GameCard extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String kind, name, desc, badge;

        GameCard(String kind, String name, String desc, String badge, Runnable onClick) {
            this.kind = kind;
            this.name = name;
            this.desc = desc;
            this.badge = badge;
            Widgets.onClick(this, onClick);
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            Widgets.smooth(g2);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(255, 255, 255, 190));
            g2.fillRoundRect(0, 0, w - 1, h - 1, 22, 22);
            g2.setColor(new Color(255, 255, 255, 240));
            g2.drawRoundRect(0, 0, w - 2, h - 2, 22, 22);

            // 그림 칸
            Color[] bg = { new Color(0xFFE3B8), new Color(0xFFD1DF), new Color(0xD9D0FF) };
            int k = kind.equals("yut") ? 0 : kind.equals("halli") ? 1 : 2;
            g2.setColor(bg[k]);
            g2.fillRoundRect(14, 14, 66, 66, 18, 18);
            g2.setStroke(new java.awt.BasicStroke(2.2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            if (k == 0) { // 윷가락 4개
                for (int i = 0; i < 4; i++) {
                    int x = 24 + i * 12;
                    g2.setColor(i == 0 ? new Color(0xC98A4B) : new Color(0xE8B27A));
                    g2.fillRoundRect(x, 24, 9, 46, 8, 8);
                    g2.setColor(new Color(0x8A5A2B));
                    if (i == 0) g2.drawLine(x + 2, 40, x + 7, 40); // 빽도 표시
                }
            } else if (k == 1) { // 종 + 과일
                g2.setColor(new Color(0xF5B700));
                g2.fillArc(30, 30, 34, 34, 0, 180);
                g2.fillRect(30, 46, 34, 6);
                g2.setColor(new Color(0xB08000));
                g2.fillOval(43, 24, 8, 8);
                g2.setColor(new Color(0xE5484D));
                g2.fillOval(24, 58, 12, 12);
                g2.setColor(new Color(0x2E9B74));
                g2.fillOval(58, 58, 12, 12);
            } else { // 체크 상자
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(30, 30, 34, 34, 8, 8);
                g2.setColor(UI.LAVENDER);
                g2.drawRoundRect(30, 30, 34, 34, 8, 8);
                g2.setStroke(new java.awt.BasicStroke(3.2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                g2.drawPolyline(new int[] { 38, 45, 57 }, new int[] { 47, 55, 39 }, 3);
            }

            g2.setColor(UI.TEXT);
            g2.setFont(UI.font(java.awt.Font.BOLD, 15f));
            g2.drawString(name, 94, 42);
            g2.setColor(UI.TEXT_SUB);
            g2.setFont(UI.font(java.awt.Font.PLAIN, 12f));
            g2.drawString(desc, 94, 64);
            // 오픈 예정 표시
            g2.setFont(UI.font(java.awt.Font.BOLD, 10.5f));
            int bw = g2.getFontMetrics().stringWidth(badge) + 14;
            g2.setColor(new Color(0xECE9FC));
            g2.fillRoundRect(w - bw - 12, 10, bw, 20, 20, 20);
            g2.setColor(UI.LAVENDER);
            g2.drawString(badge, w - bw - 5, 24);
            g2.dispose();
        }
    }

    // ===================== 메뉴 (14주차: 화면 전체가 환경설정) =====================
    // 위: 내 프로필 카드 (누르면 프로필 수정), 가운데: 미니게임 매칭 설정, 아래: 문의사항, 로그아웃
    public static class Menu extends AppFrame.Screen {
        private static final long serialVersionUID = 1L;
        private final AppFrame app;
        private final Avatar avatar = new Avatar(0, 56);
        private final JLabel nick = UI.title("", 16f), info = UI.sub("");
        private final JRadioButton any = new JRadioButton("다른 학교와도 플레이하기");
        private final JRadioButton same = new JRadioButton("같은 학교끼리 플레이하기");

        public Menu(AppFrame app) {
            super("menu");
            this.app = app;
            header("환경설정", null);

            // ---- 내 프로필 (카드 전체를 누르면 수정 화면) ----
            avatar.setLocation(40, 84);
            add(avatar);
            nick.setBounds(110, 88, 220, 24);
            add(nick);
            info.setBounds(110, 112, 220, 20);
            add(info);
            JPanel profileHit = new JPanel();
            profileHit.setOpaque(false);
            profileHit.setBounds(20, 70, W - 40, 80);
            Widgets.onClick(profileHit, () -> {
                app.setup.openEdit();
                app.go("setup", true);
            });
            add(profileHit);
            setComponentZOrder(profileHit, 0);
            UI.card(this, 20, 70, W - 40, 84);

            // ---- 미니게임 매칭 ----
            JLabel sec = UI.title("미니게임 매칭", 14f);
            sec.setBounds(28, 172, 200, 22);
            add(sec);
            ButtonGroup g = new ButtonGroup();
            int y = 210;
            for (JRadioButton b : new JRadioButton[] { any, same }) {
                g.add(b);
                b.setOpaque(false);
                b.setFont(UI.font(Font.PLAIN, 13.5f));
                b.setForeground(UI.TEXT);
                b.setFocusPainted(false);
                b.setBounds(40, y, W - 80, 28);
                add(b);
                y += 34;
            }
            any.addActionListener(e -> setSchool(false));
            same.addActionListener(e -> setSchool(true));
            JLabel note = UI.sub("랜덤 매칭에만 적용돼요. 친구 초대는 학교 상관없이 돼요");
            note.setFont(UI.font(Font.PLAIN, 11.5f));
            note.setBounds(44, 278, W - 88, 18);
            add(note);
            UI.card(this, 20, 198, W - 40, 112);

            // ---- 기타 ----
            JLabel qa = UI.title("문의사항", 15f);
            qa.setBounds(44, 348, 260, 24);
            add(qa);
            JLabel arrow = UI.sub(">");
            arrow.setBounds(W - 60, 348, 20, 24);
            add(arrow);
            JPanel qaHit = new JPanel(); // 줄 전체를 눌러도 되게
            qaHit.setOpaque(false);
            qaHit.setBounds(20, 334, W - 40, 52);
            Widgets.onClick(qaHit, () -> pick(0));
            add(qaHit);
            setComponentZOrder(qaHit, 0);
            UI.card(this, 20, 334, W - 40, 56);

            // 로그아웃: 가로 꽉 채우지 않고 가운데에 아이콘 + 글자
            int lw = 150, lx = (W - lw) / 2, ly = 420;
            JPanel out = new JPanel(null);
            out.setOpaque(false);
            out.setBounds(lx, ly, lw, 48);
            LogoutIcon ic = new LogoutIcon();
            ic.setBounds(24, 10, 28, 28);
            out.add(ic);
            JLabel ol = UI.title("로그아웃", 15f);
            ol.setForeground(LogoutIcon.DEEP);
            ol.setBounds(60, 12, 80, 24);
            out.add(ol);
            Widgets.onClick(out, () -> pick(1));
            add(out);
            setComponentZOrder(out, 0);
            UI.card(this, lx, ly, lw, 50);
            JLabel foot = UI.sub("동거생활 v0.11 / 로컬호스트쨩");
            foot.setFont(UI.font(Font.PLAIN, 11f));
            foot.setHorizontalAlignment(SwingConstants.CENTER);
            foot.setBounds(0, AppFrame.SCREEN_H - 40, W, 20);
            add(foot);
        }

        @Override
        public void onShow() {
            if (app.me == null) return;
            avatar.setIndex(app.me.avatar);
            nick.setText(app.myNick);
            info.setText(app.realName + " / " + (app.gender.equals("M") ? "남" : "여") + (app.school.isEmpty() ? "" : " / " + app.school));
            schoolChanged();
        }

        // 서버가 알려준 설정을 라디오 버튼에 반영 (/SCHOOL_MATCH)
        public void schoolChanged() {
            same.setText("같은 학교끼리 플레이하기" + (app.school.isEmpty() ? "" : " (" + app.school + ")"));
            (app.sameSchoolOnly ? same : any).setSelected(true);
        }

        private void setSchool(boolean on) {
            if (on == app.sameSchoolOnly) return;
            app.send("/SCHOOL_MATCH " + (on ? 1 : 0));
            app.toast(on ? "이제 같은 학교 학생끼리만 매칭돼요" : "다른 학교 학생과도 매칭돼요");
        }

        private void pick(int i) {
            if (i == 0) {
                app.go("ask", true); // 14주차: 팝업 대신 문의 쓰는 화면 (관리자가 답변)
            } else {
                int r = JOptionPane.showConfirmDialog(app, "로그아웃할까요?", "로그아웃", JOptionPane.YES_NO_OPTION);
                if (r == JOptionPane.YES_OPTION) app.logout();
            }
        }
    }
    // 로그아웃 아이콘 (연보라 둥근 네모 안에 사람 + 나가는 문 화살표)
    static class LogoutIcon extends JComponent {
        private static final long serialVersionUID = 1L;
        static final Color BG = new Color(0xF4E6FD), DEEP = new Color(0xB463F5), LIGHT = new Color(0xDDA8F7);

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            double k = Math.min(getWidth(), getHeight()) / 447.0; // 원본 447px 기준 좌표
            g.scale(k, k);
            g.setColor(BG);
            g.fill(new java.awt.geom.RoundRectangle2D.Double(14, 14, 419, 419, 110, 110));
            g.setColor(DEEP);
            g.fill(new java.awt.geom.Ellipse2D.Double(160, 105, 110, 110));
            java.awt.geom.Path2D body = new java.awt.geom.Path2D.Double();
            body.moveTo(112, 285);
            body.curveTo(112, 262, 125, 255, 150, 250);
            body.curveTo(175, 244, 200, 240, 220, 239);
            body.lineTo(220, 333);
            body.lineTo(130, 333);
            body.curveTo(120, 333, 112, 325, 112, 315);
            body.closePath();
            g.fill(body);
            g.setColor(LIGHT);
            g.setStroke(new BasicStroke(22, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            java.awt.geom.Path2D door = new java.awt.geom.Path2D.Double();
            door.moveTo(295, 228);
            door.lineTo(268, 228);
            door.quadTo(245, 228, 245, 251);
            door.lineTo(245, 304);
            door.quadTo(245, 327, 268, 327);
            door.lineTo(295, 327);
            g.draw(door);
            g.drawLine(268, 272, 328, 272);
            g.drawLine(308, 252, 328, 272);
            g.drawLine(308, 292, 328, 272);
            g.dispose();
        }
    }

    // 필터 깔때기 아이콘 (위 테두리 + 안쪽 가로줄, 아래로 좁아지는 몸통, 비스듬히 잘린 대롱)
    static class FunnelIcon implements javax.swing.Icon {
        private final int size;
        private final Color color;

        FunnelIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        public int getIconWidth() {
            return size;
        }

        public int getIconHeight() {
            return size;
        }

        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Widgets.smooth(g2);
            g2.translate(x, y);
            float k = size / 24f; // 24칸 기준 좌표
            g2.scale(k, k);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            java.awt.geom.Path2D p = new java.awt.geom.Path2D.Float();
            p.moveTo(2.5f, 2.5f);
            p.lineTo(21.5f, 2.5f);
            p.lineTo(14f, 12.5f);
            p.lineTo(14f, 19.5f);
            p.lineTo(10f, 22f);
            p.lineTo(10f, 12.5f);
            p.closePath();
            g2.draw(p);
            g2.draw(new java.awt.geom.Line2D.Float(4.4f, 5.6f, 19.6f, 5.6f)); // 위쪽 안쪽 줄
            g2.dispose();
        }
    }

    // 친구 추가 아이콘 (두 사람, 분홍 -> 파랑). 뒤 사람 몸통에 + / 빨간 X / 빨간 -
    static class FriendAddIcon implements javax.swing.Icon {
        static final int ADD = 0, CANCEL = 1, REMOVE = 2;
        private final int size, mark;

        FriendAddIcon(int size, int mark) {
            this.size = size;
            this.mark = mark;
        }

        public int getIconWidth() {
            return size;
        }

        public int getIconHeight() {
            return size;
        }

        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Widgets.smooth(g2);
            g2.translate(x, y);
            g2.scale(size / 48f, size / 48f); // 48칸 기준
            java.awt.GradientPaint grad = new java.awt.GradientPaint(2, 0, new Color(0xF0459F), 46, 0, new Color(0x3D86D8));
            // 뒤 사람 (오른쪽 위)
            java.awt.geom.Area back = new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Float(26, 2, 15, 18));
            back.add(new java.awt.geom.Area(new java.awt.geom.RoundRectangle2D.Float(24, 20, 22, 22, 12, 12)));
            // 앞 사람 (왼쪽 아래, 크게)
            java.awt.geom.Area front = new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Float(8, 7, 15, 18));
            front.add(new java.awt.geom.Area(new java.awt.geom.RoundRectangle2D.Float(2, 25, 27, 21, 12, 12)));
            // 앞 사람 둘레만큼 뒤 사람을 파내서 사이에 틈이 보이게
            java.awt.geom.Area gap = new java.awt.geom.Area(new BasicStroke(5f).createStrokedShape(front));
            gap.add(front);
            back.subtract(gap);
            g2.setPaint(grad);
            g2.fill(back);
            g2.fill(front);
            float mx = 37, my = 33;
            if (mark == ADD) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(3.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new java.awt.geom.Line2D.Float(mx - 4.5f, my, mx + 4.5f, my));
                g2.draw(new java.awt.geom.Line2D.Float(mx, my - 4.5f, mx, my + 4.5f));
            } else { // 흰 동그라미 위에 빨간 X 또는 -
                g2.setColor(Color.WHITE);
                g2.fill(new java.awt.geom.Ellipse2D.Float(mx - 9, my - 9, 18, 18));
                g2.setColor(new Color(0xE5486C));
                g2.setStroke(new BasicStroke(3.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new java.awt.geom.Line2D.Float(mx - 4.5f, mark == CANCEL ? my - 4.5f : my, mx + 4.5f, mark == CANCEL ? my + 4.5f : my));
                if (mark == CANCEL) g2.draw(new java.awt.geom.Line2D.Float(mx - 4.5f, my + 4.5f, mx + 4.5f, my - 4.5f));
            }
            g2.dispose();
        }
    }

    // 메시지 아이콘 (종이비행기 위에 하트 편지). 보라 버튼 위라 흰 선 + 옅은 면
    static class LetterPlaneIcon implements javax.swing.Icon {
        private final int size;

        LetterPlaneIcon(int size) {
            this.size = size;
        }

        public int getIconWidth() {
            return size;
        }

        public int getIconHeight() {
            return size;
        }

        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Widgets.smooth(g2);
            g2.translate(x, y);
            g2.scale(size / 48f, size / 48f); // 48칸 기준
            Color line = Color.WHITE, face = new Color(255, 255, 255, 70);
            g2.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // 종이비행기 (오른쪽 위 끝으로 날아감)
            java.awt.geom.Path2D plane = new java.awt.geom.Path2D.Float();
            plane.moveTo(1, 27);
            plane.lineTo(46, 7);
            plane.lineTo(31, 38);
            plane.closePath();
            g2.setColor(face);
            g2.fill(plane);
            g2.setColor(line);
            g2.draw(plane);
            java.awt.geom.Path2D fold = new java.awt.geom.Path2D.Float(); // 가운데 접힌 줄 + 아래 꼬리
            fold.moveTo(46, 7);
            fold.lineTo(17, 31);
            fold.lineTo(16, 43);
            fold.lineTo(22, 35);
            g2.draw(fold);
            // 편지 봉투 (살짝 기울여서 비행기 위에)
            java.awt.geom.AffineTransform keep = g2.getTransform();
            g2.rotate(Math.toRadians(-14), 20, 18);
            java.awt.geom.RoundRectangle2D env = new java.awt.geom.RoundRectangle2D.Float(8, 9, 26, 18, 4, 4);
            g2.setColor(UI.LAVENDER); // 뒤 비행기 선이 비치지 않게 버튼 색으로 먼저 칠함
            g2.fill(env);
            g2.setColor(new Color(255, 255, 255, 110));
            g2.fill(env);
            g2.setColor(line);
            g2.draw(env);
            java.awt.geom.Path2D flap = new java.awt.geom.Path2D.Float();
            flap.moveTo(9, 10);
            flap.lineTo(21, 20);
            flap.lineTo(33, 10);
            g2.draw(flap);
            // 하트 (봉투 가운데)
            java.awt.geom.Path2D heart = Widgets.heartPath(16.5f, 12.5f, 9f);
            g2.setColor(new Color(0xFF8FB8));
            g2.fill(heart);
            g2.setColor(line);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(heart);
            g2.setTransform(keep);
            g2.dispose();
        }
    }
}
