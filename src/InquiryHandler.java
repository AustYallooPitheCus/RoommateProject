// InquiryHandler.java
// 문의사항 (14주차). 회원이 메뉴 탭 > 문의사항에서 글을 쓰면 관리자 계정이 답변함
//   회원   /INQ_SEND 내용(URL 인코딩)      -> /INQ_OK 후 내 문의 목록 다시 보냄, 또는 /INQ_FAIL 이유
//          /INQ_MY                         -> 내 문의 목록
//   관리자 /INQ_ALL                        -> 전체 문의 목록
//          /INQ_ANSWER 번호 내용(URL 인코딩) -> 전체 목록 다시 보냄. 문의한 사람이 접속 중이면 그 사람 목록도 새로 보냄
//
// 목록은 문의 하나당 한 줄씩 보냄 (writeUTF 한 번에 64KB까지라 1000자짜리가 여러 개면 한 줄로는 넘칠 수 있음)
//   /INQ_LIST_BEGIN my|all
//   /INQ_ITEM my|all 번호,계정,닉네임,문의시간,답변시간(없으면 0),문의,답변(없으면 -)
//                    all(관리자)일 때만 뒤에 ,이름,주민번호 앞자리,성별(M/F),학번,학교 가 더 붙음 (회원 정보 확인용)
//   /INQ_LIST_END my|all
// 문의, 답변은 URL 인코딩이라 띄어쓰기, 쉼표가 안 들어있음

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public class InquiryHandler implements CommandHandler {

    static final int MAX = 1000; // 문의, 답변 최대 글자 수

    private final ServerContext ctx;
    private final ServerStore store;

    InquiryHandler(ServerContext ctx) {
        this.ctx = ctx;
        this.store = ctx.store;
    }

    @Override
    public String[] commands() {
        return new String[] { "/INQ_SEND", "/INQ_MY", "/INQ_ALL", "/INQ_ANSWER" };
    }

    // 관리자는 앱에 입장하지 않아서 입장 전에도 받게 하고, 누가 보냈는지는 아래에서 직접 검사
    @Override
    public boolean allowedBeforeJoin() {
        return true;
    }

    @Override
    public void handle(UserService u, String cmd, String[] args) {
        boolean adminCmd = cmd.equals("/INQ_ALL") || cmd.equals("/INQ_ANSWER");
        if (adminCmd && !u.isAdmin()) {
            u.WriteOne("/INQ_FAIL 관리자아님");
            return;
        }
        if (!adminCmd && !u.isJoined()) {
            u.WriteOne("/ERROR 로그인먼저");
            return;
        }
        switch (cmd) {
            case "/INQ_SEND":   send(u, args); break;
            case "/INQ_MY":     sendList(u, u.account().id); break;
            case "/INQ_ALL":    sendList(u, null); break;
            case "/INQ_ANSWER": answer(u, args); break;
        }
    }

    // 내용 검사. 문제 있으면 JoinException (실패 이유만 담아서 씀)
    private String text(String enc, String emptyReason) throws JoinException {
        String t;
        try {
            t = URLDecoder.decode(enc, StandardCharsets.UTF_8).strip();
        } catch (IllegalArgumentException e) {
            throw new JoinException("형식오류");
        }
        if (t.isEmpty()) throw new JoinException(emptyReason);
        if (t.length() > MAX) throw new JoinException("문의길이");
        return t;
    }

    private void send(UserService u, String[] args) {
        ServerStore.Inquiry q;
        try {
            if (args.length < 2) throw new JoinException("문의없음");
            q = store.addInquiry(u.account().id, text(args[1], "문의없음"));
        } catch (JoinException e) {
            u.WriteOne("/INQ_FAIL " + e.getMessage());
            return;
        }
        ctx.log("문의 " + q.no + " (" + u.nick() + ")");
        u.WriteOne("/INQ_OK");
        sendList(u, u.account().id);
        UserService admin = ctx.online(AccountDB.ADMIN_ID); // 관리자가 접속 중이면 목록 바로 갱신
        if (admin != null) sendList(admin, null);
    }

    private void answer(UserService u, String[] args) {
        ServerStore.Inquiry q;
        try {
            if (args.length < 3) throw new JoinException("답변없음");
            int no = Integer.parseInt(args[1]);
            q = store.answerInquiry(no, text(args[2], "답변없음"));
            if (q == null) throw new JoinException("없는문의");
        } catch (NumberFormatException e) {
            u.WriteOne("/INQ_FAIL 형식오류");
            return;
        } catch (JoinException e) {
            u.WriteOne("/INQ_FAIL " + e.getMessage());
            return;
        }
        ctx.log("문의 " + q.no + " 답변 완료");
        u.WriteOne("/INQ_ANSWER_OK " + q.no);
        sendList(u, null);
        UserService owner = ctx.online(q.id);
        if (owner != null && owner.isJoined()) sendList(owner, q.id);
    }

    // id가 null이면 관리자용 전체 목록
    private void sendList(UserService to, String id) {
        String kind = id == null ? "all" : "my";
        to.WriteOne("/INQ_LIST_BEGIN " + kind);
        for (String[] r : store.inquiryRows(id)) {
            String nick = store.getNick(r[1]);
            String line = r[0] + "," + r[1] + "," + (nick == null ? "-" : nick) + "," + r[2] + "," + r[3] + "," + r[4] + "," + r[5];
            AccountDB.Account a = AccountDB.find(r[1]);
            if (id == null && a != null) // 주민번호는 앞 6자리(생년월일)만, 뒷자리는 안 보냄
                line += "," + a.realName + "," + a.rrn.substring(0, 6) + "," + a.gender() + "," + a.studentId + "," + a.school;
            to.WriteOne("/INQ_ITEM " + kind + " " + line);
        }
        to.WriteOne("/INQ_LIST_END " + kind);
    }
}
