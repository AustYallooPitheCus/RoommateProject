// ServerStore.java
// 서버가 파일에 저장해 두는 정보 모음 (11주차). 서버를 껐다 켜도 남아야 하는 것들
//   nicknames.txt  계정=닉네임
//   profiles.txt   계정=프로필(Profile.encode)
//   likes.txt      계정=찜한계정,찜한계정,...
//   friends.txt    계정=친구계정,...                  (14주차 친구. 양쪽 줄에 서로 들어감)
//   friend_requests.txt  받는계정=요청보낸계정,...    (14주차 아직 수락 안 한 친구 요청)
//   dms.txt        보낸계정|받는계정|시간|종류|내용(URL 인코딩)   <- 1:1 메시지. 한 줄씩 뒤에 붙임
//                  종류: T 글자, I 내 정보(룸메 신청), P 사진, V 동영상 (종류 칸이 없는 옛날 줄은 T)
//   dm_cleared.txt 나>상대=시간   <- 14주차 채팅방 삭제. 나한테만 이 시간까지의 대화가 안 보임 (상대 쪽은 그대로)
//   inquiries.txt  번호|계정|시간|문의(URL 인코딩)|답변시간(없으면 0)|답변(URL 인코딩, 없으면 빈칸)   <- 14주차 문의사항
//   uploads/       사진, 동영상 파일 (파일 이름 = 아이디)
// 원래 RoommateServer 안에 있던 닉네임 저장 코드를 여기로 옮기고 나머지를 추가함
// 여러 사용자 스레드가 동시에 부르기 때문에 public 메소드는 전부 synchronized

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ServerStore {

    private static final Path NICK_FILE = Paths.get("nicknames.txt");
    private static final Path PROFILE_FILE = Paths.get("profiles.txt");
    private static final Path LIKE_FILE = Paths.get("likes.txt");
    private static final Path DM_FILE = Paths.get("dms.txt");
    private static final Path FRIEND_FILE = Paths.get("friends.txt");
    private static final Path REQUEST_FILE = Paths.get("friend_requests.txt");
    private static final Path SCHOOL_FILE = Paths.get("school_match.txt"); // 14주차: 같은 학교끼리만 매칭하는 계정
    private static final Path INQUIRY_FILE = Paths.get("inquiries.txt"); // 14주차: 문의사항
    private static final Path CLEARED_FILE = Paths.get("dm_cleared.txt"); // 14주차: 채팅방 삭제

    // 문의 하나 (14주차). 답변은 나중에 관리자가 채움
    public static class Inquiry {
        public final int no;
        public final String id, text;
        public final long time;
        public long answerTime; // 0이면 아직 답변 없음
        public String answer = "";

        Inquiry(int no, String id, long time, String text) {
            this.no = no;
            this.id = id;
            this.time = time;
            this.text = text;
        }

        boolean answered() {
            return answerTime > 0;
        }

        String line() {
            return no + "|" + id + "|" + time + "|" + URLEncoder.encode(text, StandardCharsets.UTF_8) + "|" + answerTime + "|"
                    + URLEncoder.encode(answer, StandardCharsets.UTF_8);
        }
    }

    // 1:1 메시지 하나 (계정 아이디로 저장. 화면에 보낼 때 닉네임으로 바꿈)
    public static class Dm {
        public final String from, to, kind, text;
        public final long time;

        Dm(String from, String to, long time, String kind, String text) {
            this.from = from;
            this.to = to;
            this.time = time;
            this.kind = kind;
            this.text = text;
        }
    }

    private final Map<String, String> nicknames = new LinkedHashMap<>();
    private final Map<String, Profile> profiles = new LinkedHashMap<>();
    private final Map<String, LinkedHashSet<String>> likes = new LinkedHashMap<>();
    private final List<Dm> dms = new ArrayList<>();
    private final Map<String, LinkedHashSet<String>> friends = new LinkedHashMap<>();
    private final Map<String, LinkedHashSet<String>> requests = new LinkedHashMap<>(); // 받는 사람 -> 보낸 사람들
    private final LinkedHashSet<String> sameSchool = new LinkedHashSet<>(); // 같은 학교끼리만 매칭 (기본은 다른 학교와도)
    private final List<Inquiry> inquiries = new ArrayList<>();
    private final Map<String, Long> cleared = new LinkedHashMap<>(); // "나>상대" -> 삭제한 시간
    private final Consumer<String> log; // 서버 화면에 찍기

    public ServerStore(Consumer<String> log) {
        this.log = log;
    }

    // ===================== 읽기 / 쓰기 =====================

    public synchronized void load() {
        for (String line : readLines(NICK_FILE)) {
            String[] kv = split(line);
            if (kv != null) nicknames.put(kv[0], kv[1]);
        }
        for (String line : readLines(PROFILE_FILE)) {
            String[] kv = split(line);
            if (kv == null) continue;
            try {
                profiles.put(kv[0], Profile.decode(kv[1]));
            } catch (IllegalArgumentException e) {
                log.accept("프로필 줄 무시 (" + kv[0] + "): " + e.getMessage()); // 한 줄이 깨져도 나머지는 읽음
            }
        }
        readSets(LIKE_FILE, likes);
        readSets(FRIEND_FILE, friends);
        readSets(REQUEST_FILE, requests);
        for (String line : readLines(SCHOOL_FILE)) {
            String[] kv = split(line);
            if (kv != null && kv[1].equals("1")) sameSchool.add(kv[0]);
        }
        for (String line : readLines(DM_FILE)) {
            String[] p = line.split("\\|", 5); // 내용은 URL 인코딩이라 | 가 안 들어있음
            if (p.length != 4 && p.length != 5) continue;
            try {
                String kind = p.length == 5 ? p[3] : "T";
                dms.add(new Dm(p[0], p[1], Long.parseLong(p[2]), kind, URLDecoder.decode(p[p.length - 1], StandardCharsets.UTF_8)));
            } catch (IllegalArgumentException e) {
                log.accept("메시지 줄 무시: " + e.getMessage());
            }
        }
        for (String line : readLines(CLEARED_FILE)) {
            String[] kv = split(line);
            if (kv == null) continue;
            try {
                cleared.put(kv[0], Long.parseLong(kv[1]));
            } catch (NumberFormatException e) {
                log.accept("채팅방 삭제 줄 무시: " + line);
            }
        }
        for (String line : readLines(INQUIRY_FILE)) {
            String[] p = line.split("\\|", -1);
            if (p.length != 6) continue;
            try {
                Inquiry q = new Inquiry(Integer.parseInt(p[0]), p[1], Long.parseLong(p[2]), URLDecoder.decode(p[3], StandardCharsets.UTF_8));
                q.answerTime = Long.parseLong(p[4]);
                q.answer = URLDecoder.decode(p[5], StandardCharsets.UTF_8);
                inquiries.add(q);
            } catch (IllegalArgumentException e) {
                log.accept("문의 줄 무시: " + e.getMessage());
            }
        }
        if (profiles.isEmpty()) seed();
        log.accept("불러옴: 닉네임 " + nicknames.size() + ", 프로필 " + profiles.size() + ", 메시지 " + dms.size());
    }

    private List<String> readLines(Path p) {
        try {
            return Files.readAllLines(p, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            return Collections.emptyList(); // 처음 실행
        } catch (IOException e) {
            log.accept(p + " 읽기 실패: " + e);
            return Collections.emptyList();
        }
    }

    // "계정=계정,계정" 줄들을 표로 (찜, 친구, 친구 요청이 다 같은 모양)
    private void readSets(Path p, Map<String, LinkedHashSet<String>> map) {
        for (String line : readLines(p)) {
            String[] kv = split(line);
            if (kv == null) continue;
            LinkedHashSet<String> set = new LinkedHashSet<>();
            for (String t : kv[1].split(",")) if (!t.isEmpty()) set.add(t);
            map.put(kv[0], set);
        }
    }

    private void writeSets(Path p, Map<String, LinkedHashSet<String>> map) {
        Map<String, String> m = new LinkedHashMap<>();
        for (Map.Entry<String, LinkedHashSet<String>> e : map.entrySet()) {
            if (!e.getValue().isEmpty()) m.put(e.getKey(), String.join(",", e.getValue()));
        }
        writeMap(p, m);
    }

    private static String[] split(String line) {
        int i = line.indexOf('=');
        return i > 0 ? new String[] { line.substring(0, i), line.substring(i + 1) } : null;
    }

    private void writeMap(Path p, Map<String, String> map) {
        ArrayList<String> lines = new ArrayList<>();
        for (Map.Entry<String, String> e : map.entrySet()) lines.add(e.getKey() + "=" + e.getValue());
        try {
            Files.write(p, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.accept(p + " 저장 실패: " + e); // 저장이 안 돼도 지금 실행 중에는 그대로 씀
        }
    }

    private void saveNicknames() {
        writeMap(NICK_FILE, nicknames);
    }

    private void saveProfiles() {
        Map<String, String> m = new LinkedHashMap<>();
        for (Map.Entry<String, Profile> e : profiles.entrySet()) m.put(e.getKey(), e.getValue().encode());
        writeMap(PROFILE_FILE, m);
    }

    private void saveLikes() {
        writeSets(LIKE_FILE, likes);
    }

    // ===================== 닉네임 =====================

    public synchronized String getNick(String id) {
        return nicknames.get(id);
    }

    public synchronized String idByNick(String nick) {
        for (Map.Entry<String, String> e : nicknames.entrySet()) if (e.getValue().equals(nick)) return e.getKey();
        return null;
    }

    // 다른 계정이 쓰는 닉네임이면 JoinException
    public synchronized void setNick(String id, String nick) throws JoinException {
        String owner = idByNick(nick);
        if (owner != null && !owner.equals(id)) throw new JoinException("닉네임중복");
        nicknames.put(id, nick);
        saveNicknames();
    }

    // ===================== 프로필 =====================

    public synchronized Profile getProfile(String id) {
        return profiles.get(id);
    }

    public synchronized void setProfile(String id, Profile p) {
        profiles.put(id, p);
        saveProfiles();
    }

    // 닉네임이랑 프로필이 둘 다 있는 계정 (= 설정을 끝낸 회원)
    public synchronized List<String> members() {
        ArrayList<String> r = new ArrayList<>();
        for (String id : profiles.keySet()) if (nicknames.containsKey(id)) r.add(id);
        return r;
    }

    // ===================== 찜 =====================

    public synchronized boolean isLiked(String id, String target) {
        LinkedHashSet<String> s = likes.get(id);
        return s != null && s.contains(target);
    }

    public synchronized void setLike(String id, String target, boolean on) {
        LinkedHashSet<String> s = likes.computeIfAbsent(id, k -> new LinkedHashSet<>());
        if (on) s.add(target);
        else s.remove(target);
        saveLikes();
    }

    // ===================== 친구 (14주차) =====================
    // 찜은 나 혼자 누르는 것, 친구는 요청을 상대가 수락해야 됨 (서로 친구)

    public synchronized boolean isFriend(String a, String b) {
        LinkedHashSet<String> s = friends.get(a);
        return s != null && s.contains(b);
    }

    // from이 to에게 친구 요청을 보내 놓은 상태인지
    public synchronized boolean requested(String from, String to) {
        LinkedHashSet<String> s = requests.get(to);
        return s != null && s.contains(from);
    }

    public synchronized List<String> friendsOf(String id) {
        return new ArrayList<>(friends.getOrDefault(id, new LinkedHashSet<>()));
    }

    // 나에게 온 요청 (보낸 사람들)
    public synchronized List<String> requestsTo(String id) {
        return new ArrayList<>(requests.getOrDefault(id, new LinkedHashSet<>()));
    }

    // 내가 보낸 요청 (받는 사람들)
    public synchronized List<String> requestsFrom(String id) {
        ArrayList<String> r = new ArrayList<>();
        for (Map.Entry<String, LinkedHashSet<String>> e : requests.entrySet()) if (e.getValue().contains(id)) r.add(e.getKey());
        return r;
    }

    public synchronized void addRequest(String from, String to) {
        requests.computeIfAbsent(to, k -> new LinkedHashSet<>()).add(from);
        writeSets(REQUEST_FILE, requests);
    }

    public synchronized void removeRequest(String from, String to) {
        LinkedHashSet<String> s = requests.get(to);
        if (s != null) s.remove(from);
        writeSets(REQUEST_FILE, requests);
    }

    // 서로 친구로 (양쪽 요청은 지움)
    public synchronized void makeFriends(String a, String b) {
        friends.computeIfAbsent(a, k -> new LinkedHashSet<>()).add(b);
        friends.computeIfAbsent(b, k -> new LinkedHashSet<>()).add(a);
        removeRequest(a, b);
        removeRequest(b, a);
        writeSets(FRIEND_FILE, friends);
    }

    public synchronized void unfriend(String a, String b) {
        LinkedHashSet<String> s = friends.get(a);
        if (s != null) s.remove(b);
        s = friends.get(b);
        if (s != null) s.remove(a);
        writeSets(FRIEND_FILE, friends);
    }

    // ===================== 미니게임 매칭 설정 (14주차) =====================
    // 기본은 "다른 학교와도 플레이하기". 고른 계정만 school_match.txt에 "계정=1"로 남김

    public synchronized boolean sameSchoolOnly(String id) {
        return sameSchool.contains(id);
    }

    public synchronized void setSameSchoolOnly(String id, boolean on) {
        if (on) sameSchool.add(id);
        else sameSchool.remove(id);
        Map<String, String> m = new LinkedHashMap<>();
        for (String a : sameSchool) m.put(a, "1");
        writeMap(SCHOOL_FILE, m);
    }

    // ===================== 문의사항 (14주차) =====================

    public synchronized Inquiry addInquiry(String id, String text) {
        int no = inquiries.isEmpty() ? 1 : inquiries.get(inquiries.size() - 1).no + 1;
        Inquiry q = new Inquiry(no, id, System.currentTimeMillis(), text);
        inquiries.add(q);
        try {
            Files.write(INQUIRY_FILE, (q.line() + "\n").getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            log.accept("문의 저장 실패: " + e);
        }
        return q;
    }

    // 답변 달기 (이미 있으면 고쳐 씀). 없는 번호면 null
    public synchronized Inquiry answerInquiry(int no, String answer) {
        for (Inquiry q : inquiries) {
            if (q.no != no) continue;
            q.answer = answer;
            q.answerTime = System.currentTimeMillis();
            ArrayList<String> lines = new ArrayList<>();
            for (Inquiry x : inquiries) lines.add(x.line());
            try {
                Files.write(INQUIRY_FILE, lines, StandardCharsets.UTF_8);
            } catch (IOException e) {
                log.accept("문의 저장 실패: " + e);
            }
            return q;
        }
        return null;
    }

    // 한 사람 것만 (id가 null이면 전부). 보내는 동안 답변이 바뀌어도 안 꼬이게 줄 문자열로 복사해서 줌
    public synchronized List<String[]> inquiryRows(String id) {
        List<String[]> out = new ArrayList<>();
        for (Inquiry q : inquiries) {
            if (id != null && !q.id.equals(id)) continue;
            out.add(new String[] { String.valueOf(q.no), q.id, String.valueOf(q.time), String.valueOf(q.answerTime),
                    URLEncoder.encode(q.text, StandardCharsets.UTF_8), q.answered() ? URLEncoder.encode(q.answer, StandardCharsets.UTF_8) : "-" });
        }
        return out;
    }

    // ===================== 1:1 메시지 =====================

    public synchronized Dm addDm(String from, String to, String kind, String text) {
        Dm d = new Dm(from, to, System.currentTimeMillis(), kind, text);
        dms.add(d);
        String line = from + "|" + to + "|" + d.time + "|" + kind + "|" + URLEncoder.encode(text, StandardCharsets.UTF_8) + "\n";
        try {
            Files.write(DM_FILE, line.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            log.accept("메시지 저장 실패: " + e);
        }
        return d;
    }

    // 두 사람 사이 대화 전체 (오래된 것부터)
    // a가 보는 a, b 대화. a가 채팅방을 삭제했으면 그 뒤에 온 것만
    public synchronized List<Dm> conversation(String a, String b) {
        ArrayList<Dm> r = new ArrayList<>();
        long after = clearedAt(a, b);
        for (Dm d : dms) {
            if (d.time <= after) continue;
            if ((d.from.equals(a) && d.to.equals(b)) || (d.from.equals(b) && d.to.equals(a))) r.add(d);
        }
        return r;
    }

    // ===== 채팅방 삭제 (14주차) =====
    // 메시지 자체는 안 지움. 상대 화면에는 그대로 남고, 내 쪽에서만 지금까지의 대화가 사라짐
    // 그 뒤에 새 메시지가 오가면 채팅방이 다시 생김 (카톡 나가기랑 비슷)

    private long clearedAt(String me, String other) {
        Long t = cleared.get(me + ">" + other);
        return t == null ? 0 : t;
    }

    public synchronized void clearDm(String me, String other) {
        cleared.put(me + ">" + other, System.currentTimeMillis());
        Map<String, String> m = new LinkedHashMap<>();
        for (Map.Entry<String, Long> e : cleared.entrySet()) m.put(e.getKey(), String.valueOf(e.getValue()));
        writeMap(CLEARED_FILE, m);
    }

    // 나랑 대화한 사람별 마지막 메시지 (최근 대화가 앞으로)
    public synchronized List<Dm> lastPerPartner(String me) {
        LinkedHashMap<String, Dm> last = new LinkedHashMap<>();
        for (Dm d : dms) {
            if (!d.from.equals(me) && !d.to.equals(me)) continue;
            String other = d.from.equals(me) ? d.to : d.from;
            if (d.time <= clearedAt(me, other)) continue; // 내가 삭제한 채팅방
            last.remove(other); // 다시 넣어서 순서를 맨 뒤로
            last.put(other, d);
        }
        ArrayList<Dm> r = new ArrayList<>(last.values());
        Collections.reverse(r);
        return r;
    }

    // ===================== 처음 실행할 때 기본 회원 =====================
    // 둘러보기, 랜덤매칭에 사람이 보이도록 테스트 계정 일부를 미리 "가입한 사람"으로 만들어 둠
    // naver08~10, naver18~20은 비워둬서 처음 로그인하는 흐름도 시연할 수 있게 함
    private void seed() {
        String[][] seed = {
            // 계정, 닉네임, 프로필
            { "naver01", "아침러너", "0|2|1|1|1|0,0,0,0,1,0|ESTJ" },
            { "naver02", "조용한곰", "1|1|1|3|0|0,0,1,0,0,2|ISFJ" },
            { "naver03", "밤샘코더", "2|3|1|1|1|1,1,2,1,2,1|INTP" },
            { "naver04", "깔끔쟁이", "3|0|1|4|1|0,0,0,0,0,0|ISTJ" },
            { "naver05", "고양이집사", "4|2|0|5|1|1,0,1,1,1,2|INFP" },
            { "naver06", "헬스보이", "5|1|1|0|1|0,2,1,2,2,0|ESTP" },
            { "naver07", "기타치는남자", "6|3|1|5|0|1,1,2,0,2,1|ENFP" },
            { "naver11", "새벽요정", "7|0|1|2|1|0,0,0,0,0,1|INFJ" },
            { "naver12", "정리왕", "0|3|1|4|1|0,0,0,0,1,0|ESTJ" },
            { "naver13", "야행성부엉이", "1|1|1|1|1|1,0,1,0,2,2|INTP" },
            { "naver14", "식물집사", "2|2|0|6|1|0,0,0,1,0,1|ISFP" },
            { "naver15", "커피중독", "3|0|1|5|1|1,1,1,0,1,0|ENFP" },
            { "naver16", "책읽는밤", "4|2|1|2|0|1,0,0,0,0,2|INFJ" },
            { "naver17", "뜨개질러", "5|1|1|7|1|0,0,1,0,1,1|ISFJ" },
        };
        for (String[] s : seed) {
            if (!nicknames.containsKey(s[0]) && idByNick(s[1]) == null) nicknames.put(s[0], s[1]);
            if (nicknames.containsKey(s[0])) profiles.put(s[0], Profile.decode(s[2] + "|" + AccountDB.find(s[0]).studentId)); // 학번은 계정 DB에서
        }
        saveNicknames();
        saveProfiles();
        log.accept("처음 실행이라 기본 회원 " + profiles.size() + "명을 만들었어요");
    }
}
