// FriendHandler.java
// 친구 (14주차). 찜은 혼자 누르는 것이고, 친구는 요청을 보내고 상대가 수락해야 서로 친구가 됨
//   /FRIEND_REQ 닉       친구 요청 (상대도 나한테 요청을 보내 놓았으면 바로 친구)
//   /FRIEND_ACCEPT 닉    받은 요청 수락
//   /FRIEND_DECLINE 닉   받은 요청 거절
//   /FRIEND_CANCEL 닉    보낸 요청 취소
//   /FRIEND_DEL 닉       친구 끊기
//   /FRIENDS             친구 탭 목록 -> /FRIENDS_LIST 친구들, /FRIEND_RECV_LIST 받은 요청, /FRIEND_SENT_LIST 보낸 요청
// 결과는 나한테 /FRIEND_OK 종류 닉 (종류: 요청, 수락, 거절, 취소, 삭제)
// 상대가 접속 중이면 /FRIEND_NOTICE 종류 내닉 (요청, 수락은 알림, 갱신은 목록만 다시 받으라는 뜻)
// 미니게임 친구 초대도 이 친구만 됨 (Matchmaker.isFriend)
// 실패는 /FAIL 명령 이유

import java.util.List;

public class FriendHandler implements CommandHandler {

    private final ServerContext ctx;
    private final ServerStore store;
    private final MemberHandler members;

    FriendHandler(ServerContext ctx, MemberHandler members) {
        this.ctx = ctx;
        this.store = ctx.store;
        this.members = members;
    }

    @Override
    public String[] commands() {
        return new String[] { "/FRIEND_REQ", "/FRIEND_ACCEPT", "/FRIEND_DECLINE", "/FRIEND_CANCEL", "/FRIEND_DEL", "/FRIENDS" };
    }

    @Override
    public void handle(UserService u, String cmd, String[] args) {
        try {
            if (cmd.equals("/FRIENDS")) {
                list(u);
                return;
            }
            if (args.length != 2) throw new JoinException("형식오류");
            String me = u.account().id;
            String id = members.memberByNick(u, args[1]); // 같은 성별 회원만
            switch (cmd) {
                case "/FRIEND_REQ":     request(u, me, id, args[1]); break;
                case "/FRIEND_ACCEPT":  accept(u, me, id, args[1]); break;
                case "/FRIEND_DECLINE":
                    if (!store.requested(id, me)) throw new JoinException("요청없음");
                    store.removeRequest(id, me);
                    done(u, "거절", args[1], id, "갱신");
                    break;
                case "/FRIEND_CANCEL":
                    if (!store.requested(me, id)) throw new JoinException("요청없음");
                    store.removeRequest(me, id);
                    done(u, "취소", args[1], id, "갱신");
                    break;
                case "/FRIEND_DEL":
                    if (!store.isFriend(me, id)) throw new JoinException("친구아님");
                    store.unfriend(me, id);
                    done(u, "삭제", args[1], id, "갱신");
                    break;
            }
        } catch (JoinException e) {
            u.WriteOne("/FAIL " + cmd + " " + e.getMessage());
        }
    }

    private void request(UserService u, String me, String id, String nick) throws JoinException {
        if (store.isFriend(me, id)) throw new JoinException("이미친구");
        if (store.requested(me, id)) throw new JoinException("이미요청");
        if (store.requested(id, me)) { // 상대가 먼저 보내 놓았으면 그냥 수락한 것으로
            accept(u, me, id, nick);
            return;
        }
        store.addRequest(me, id);
        done(u, "요청", nick, id, "요청");
    }

    private void accept(UserService u, String me, String id, String nick) throws JoinException {
        if (!store.requested(id, me)) throw new JoinException("요청없음");
        store.makeFriends(me, id);
        done(u, "수락", nick, id, "수락");
    }

    // 나한테 결과, 상대가 접속 중이면 알림
    private void done(UserService u, String kind, String nick, String otherId, String notice) {
        u.WriteOne("/FRIEND_OK " + kind + " " + nick);
        UserService o = ctx.online(otherId);
        if (o != null) o.WriteOne("/FRIEND_NOTICE " + notice + " " + u.nick());
    }

    private void list(UserService u) {
        String me = u.account().id;
        u.WriteOne("/FRIENDS_LIST " + members.entries(u, store.friendsOf(me)));
        List<String> recv = store.requestsTo(me);
        u.WriteOne("/FRIEND_RECV_LIST " + members.entries(u, recv));
        u.WriteOne("/FRIEND_SENT_LIST " + members.entries(u, store.requestsFrom(me)));
    }
}
