// Member.java
// 클라이언트에서 다른 회원 한 명 (11주차)
// 서버가 보내는 목록 한 칸 "닉네임:프로필:궁합%:찜했는지:친구상태"를 풀어서 담음
// 친구상태 (14주차): 0 아무것도, 1 내가 요청 보냄, 2 나한테 요청 옴, 3 친구
// 학교 (14주차): 맨 뒤에 붙음. 예전 서버면 없음

import java.util.ArrayList;
import java.util.List;

public class Member {

    public final String nick;
    public final Profile profile; // 비공개 학년/학과는 -1
    public final int score;
    public boolean liked;
    public int friend;
    public final String school;

    public static final int NONE = 0, SENT = 1, RECEIVED = 2, FRIEND = 3;

    private Member(String nick, Profile profile, int score, boolean liked, int friend, String school) {
        this.nick = nick;
        this.school = school;
        this.profile = profile;
        this.score = score;
        this.liked = liked;
        this.friend = friend;
    }

    public static Member parse(String entry) {
        String[] p = entry.split(":");
        int f = p.length > 4 ? Integer.parseInt(p[4]) : NONE;
        String school = p.length > 5 && !p[5].equals("-") ? p[5] : "";
        return new Member(p[0], Profile.decodePublic(p[1]), Integer.parseInt(p[2]), p[3].equals("1"), f, school);
    }

    // "칸;칸;칸" -> 목록. 이상한 칸은 건너뜀
    public static List<Member> parseList(String data) {
        ArrayList<Member> r = new ArrayList<>();
        if (data == null || data.isEmpty()) return r;
        for (String e : data.split(";")) {
            try {
                r.add(parse(e));
            } catch (RuntimeException ex) {
                System.out.println("목록 칸 무시: " + e);
            }
        }
        return r;
    }
}
