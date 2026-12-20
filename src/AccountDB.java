// AccountDB.java
// 네이버 간편로그인을 흉내 내는 테스트 계정 20개 (남 10, 여 10)
// 시작 화면에는 카카오, 네이버 버튼이 다 있지만 지금은 네이버로 로그인하는 경우만 만듦
// 실제 간편로그인은 Swing 소켓 앱에 붙일 수 없어서, 서버 안에 "로그인 제공자가 가진 정보"를 넣어둠
//
// 주민번호는 전부 테스트용 가짜 번호
//   앞 6자리: 생년월일 (YYMMDD)
//   뒷 7자리: 성별 숫자 1자리 + 000001 ~ 000020 순번  -> 실제 누군가의 번호와 겹칠 일이 없게 일부러 이렇게 만듦
//   성별 숫자: 1900년대생 남 1 / 여 2, 2000년대생 남 3 / 여 4
//
// 우리 서버(RoommateServer)는 이 주민번호를 그대로 쓰거나 저장하지 않고,
// 로그인할 때 이름, 생년월일, 성별만 뽑아서 씀
//
// 학교 (14주차): 학번처럼 로그인 정보에 들어 있는 것으로 침. 성별마다 6명 한성대, 4명 홍익대
// 미니게임 랜덤 매칭에서 "같은 학교끼리만"을 고른 사람은 같은 학교 사람하고만 만남 (메뉴 탭 = 환경설정)
//
// 관리자 (14주차): 문의사항에 답변하는 계정. 회원이 아니라서 ACCOUNTS 목록에는 안 넣고 따로 둠
// 로그인 계정 고르는 창 맨 아래에 "관리자 (admin)"로 나오고, 고르면 앱 대신 문의 관리 화면으로 감

public class AccountDB {

    // 계정 하나
    public static class Account {
        public final String id;        // 간편로그인 계정 아이디
        public final String realName;  // 실명
        public final String rrn;       // 주민번호 (테스트용)
        public final String studentId; // 학번 (테스트용, 임의로 만든 7자리)
        public final String school;    // 학교 (14주차, 띄어쓰기 없이)

        Account(String id, String realName, String rrn, String studentId, String school) {
            this.id = id;
            this.realName = realName;
            this.rrn = rrn;
            this.studentId = studentId;
            this.school = school;
        }

        // 관리자 계정인지 (관리자는 성별, 학교, 프로필이 없음)
        public boolean isAdmin() {
            return id.equals(ADMIN_ID);
        }

        // 뒷자리 첫 숫자. "980314-1000001" -> '1'
        public char genderDigit() {
            return rrn.charAt(7);
        }

        // "M" 또는 "F"
        public String gender() {
            char d = genderDigit();
            return (d == '1' || d == '3') ? "M" : "F";
        }

        // "1998-03-14" 형식. 성별 숫자로 1900년대/2000년대를 구분
        public String birthDate() {
            char d = genderDigit();
            String century = (d == '1' || d == '2') ? "19" : "20";
            return century + rrn.substring(0, 2) + "-" + rrn.substring(2, 4) + "-" + rrn.substring(4, 6);
        }

        // 네이버 로그인으로 받는 휴대폰 번호 (테스트용이라 010-0000-00번호)
        public String phone() {
            return "010-0000-00" + id.substring(id.length() - 2);
        }

        // 계정 고르는 화면에 보여줄 이름. 가운데 글자를 가림 (김민준 -> 김*준)
        public String maskedName() {
            if (realName.length() <= 2) return realName.charAt(0) + "*";
            return realName.charAt(0) + "*" + realName.substring(2);
        }
    }

    private static final String HS = "한성대학교", HI = "홍익대학교";

    public static final Account[] ACCOUNTS = {
        // 남자 10명
        new Account("naver01", "김민준", "980314-1000001", "2271301", HS),
        new Account("naver02", "이도윤", "010722-3000002", "2471302", HS),
        new Account("naver03", "박서준", "990105-1000003", "2171303", HS),
        new Account("naver04", "최예준", "021118-3000004", "2571304", HS),
        new Account("naver05", "정시우", "970830-1000005", "2271305", HS),
        new Account("naver06", "강하준", "040226-3000006", "2471306", HS),
        new Account("naver07", "조지호", "000909-3000007", "2171307", HI),
        new Account("naver08", "윤주원", "961201-1000008", "2271308", HI),
        new Account("naver09", "장지후", "030417-3000009", "2371309", HI),
        new Account("naver10", "임건우", "990621-1000010", "2571310", HI),
        // 여자 10명
        new Account("naver11", "김서연", "010312-4000011", "2571311", HS),
        new Account("naver12", "이서윤", "980725-2000012", "2171312", HS),
        new Account("naver13", "박지우", "030108-4000013", "2471313", HS),
        new Account("naver14", "최하은", "970514-2000014", "2371314", HS),
        new Account("naver15", "정민서", "021030-4000015", "2571315", HS),
        new Account("naver16", "강지민", "001224-4000016", "2371316", HS),
        new Account("naver17", "조윤서", "990219-2000017", "2471317", HI),
        new Account("naver18", "윤채원", "040607-4000018", "2471318", HI),
        new Account("naver19", "장지아", "960911-2000019", "2271319", HI),
        new Account("naver20", "임다은", "011103-4000020", "2571320", HI),
    };

    public static final String ADMIN_ID = "admin";
    public static final Account ADMIN = new Account(ADMIN_ID, "관리자", "000000-0000000", "-", "-");

    // 아이디로 찾기. 없으면 null
    public static Account find(String id) {
        if (ADMIN_ID.equals(id)) return ADMIN;
        for (Account a : ACCOUNTS) {
            if (a.id.equals(id)) return a;
        }
        return null;
    }
}
