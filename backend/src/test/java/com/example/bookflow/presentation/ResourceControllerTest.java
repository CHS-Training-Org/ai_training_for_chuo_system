package com.example.bookflow.presentation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.bookflow.support.BaseControllerTest;
import com.example.bookflow.support.WithMockAdmin;
import com.example.bookflow.support.WithMockMember;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * {@link ResourceController} 結合テスト（api-spec.md §リソース 準拠）。
 *
 * <p>テストデータは {@link JdbcTemplate} で直接挿入・削除し、H2 インメモリ DB を使用する。 ロール別アクセス制御・リソース
 * CRUD・空き照会のレスポンス形状を確認する。
 *
 * <p>テスト命名規約（ADR-018）: {@code methodName_condition_expectedBehavior}
 */
class ResourceControllerTest extends BaseControllerTest {

  // ---- テスト用固定 ID ----
  private static final UUID DEPT_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
  private static final UUID USER_ID = UUID.fromString("10000000-0000-0000-0000-000000000002");
  private static final UUID ADMIN_USER_ID = UUID.fromString("10000000-0000-0000-0000-000000000003");
  private static final UUID ACTIVE_RESOURCE_ID =
      UUID.fromString("10000000-0000-0000-0000-000000000010");
  private static final UUID INACTIVE_RESOURCE_ID =
      UUID.fromString("10000000-0000-0000-0000-000000000011");
  private static final UUID RESERVATION_ID =
      UUID.fromString("10000000-0000-0000-0000-000000000020");

  private static final LocalDateTime RESERVATION_START = LocalDateTime.of(2025, 6, 2, 10, 0);
  private static final LocalDateTime RESERVATION_END = LocalDateTime.of(2025, 6, 2, 12, 0);

  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void insertSeedData() {
    // Department
    jdbcTemplate.update("INSERT INTO departments (id, name) VALUES (?, ?)", DEPT_ID, "テスト部");

    // Users（MEMBER + ADMIN）
    jdbcTemplate.update(
        "INSERT INTO users (id, cognito_sub, name, email, department_id, role, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
        USER_ID,
        "test-member-sub",
        "テスト会員",
        "member@example.com",
        DEPT_ID,
        "MEMBER",
        LocalDateTime.of(2025, 4, 1, 9, 0));
    jdbcTemplate.update(
        "INSERT INTO users (id, cognito_sub, name, email, department_id, role, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
        ADMIN_USER_ID,
        "test-admin-sub",
        "管理者",
        "admin@example.com",
        DEPT_ID,
        "ADMIN",
        LocalDateTime.of(2025, 4, 1, 9, 0));

    // Resources（active + inactive）
    jdbcTemplate.update(
        "INSERT INTO resources (id, name, category, requires_approval, is_active, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        ACTIVE_RESOURCE_ID,
        "第1会議室",
        "ROOM",
        false,
        true,
        LocalDateTime.of(2025, 4, 1, 9, 0));
    jdbcTemplate.update(
        "INSERT INTO resources (id, name, category, requires_approval, is_active, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?)",
        INACTIVE_RESOURCE_ID,
        "旧備品A",
        "EQUIPMENT",
        false,
        false,
        LocalDateTime.of(2025, 4, 1, 9, 0));

    // Reservation（APPROVED・2025-06-02 10:00〜12:00）
    jdbcTemplate.update(
        "INSERT INTO reservations"
            + " (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        RESERVATION_ID,
        ACTIVE_RESOURCE_ID,
        USER_ID,
        RESERVATION_START,
        RESERVATION_END,
        "テスト用予約",
        "APPROVED",
        LocalDateTime.of(2025, 4, 1, 9, 0),
        LocalDateTime.of(2025, 4, 1, 9, 0));
  }

  @AfterEach
  void deleteSeedData() {
    jdbcTemplate.update("DELETE FROM reservations WHERE id = ?", RESERVATION_ID);
    jdbcTemplate.update("DELETE FROM resources WHERE id = ?", ACTIVE_RESOURCE_ID);
    jdbcTemplate.update("DELETE FROM resources WHERE id = ?", INACTIVE_RESOURCE_ID);
    jdbcTemplate.update("DELETE FROM users WHERE id = ?", USER_ID);
    jdbcTemplate.update("DELETE FROM users WHERE id = ?", ADMIN_USER_ID);
    jdbcTemplate.update("DELETE FROM departments WHERE id = ?", DEPT_ID);
  }

  // ---------------------------------------------------------------------------
  // GET /api/resources — 一覧
  // ---------------------------------------------------------------------------

  @Test
  @WithMockMember
  void list_memberWithoutFilter_returnsActiveResourcesOnly() throws Exception {
    mockMvc
        .perform(get("/api/resources").accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isArray())
        .andExpect(jsonPath("$.content[?(@.id == '" + ACTIVE_RESOURCE_ID + "')]").exists())
        .andExpect(jsonPath("$.content[?(@.id == '" + INACTIVE_RESOURCE_ID + "')]").doesNotExist());
  }

  @Test
  @WithMockAdmin
  void list_adminWithoutFilter_returnsAllResourcesIncludingInactive() throws Exception {
    mockMvc
        .perform(get("/api/resources").accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id == '" + ACTIVE_RESOURCE_ID + "')]").exists())
        .andExpect(jsonPath("$.content[?(@.id == '" + INACTIVE_RESOURCE_ID + "')]").exists());
  }

  @Test
  @WithMockMember
  void list_withTimeRangeOverlappingReservation_excludesOccupiedResource() throws Exception {
    // seed した APPROVED 予約（10:00〜12:00）と重複する範囲で照会
    mockMvc
        .perform(
            get("/api/resources")
                .param("from", "2025-06-02T09:00:00")
                .param("to", "2025-06-02T11:00:00")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id == '" + ACTIVE_RESOURCE_ID + "')]").doesNotExist());
  }

  @Test
  @WithMockMember
  void list_withTimeRangeAdjacentToReservation_includesResource() throws Exception {
    // 隣接（to == 予約開始・非重複）
    mockMvc
        .perform(
            get("/api/resources")
                .param("from", "2025-06-02T08:00:00")
                .param("to", "2025-06-02T10:00:00")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[?(@.id == '" + ACTIVE_RESOURCE_ID + "')]").exists());
  }

  @Test
  @WithMockMember
  void list_fromOnlyWithoutTo_returns400ValidationError() throws Exception {
    // from だけ指定・to なし → 同時指定必須違反 → 400 VALIDATION_ERROR
    mockMvc
        .perform(
            get("/api/resources")
                .param("from", "2025-06-02T09:00:00")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockMember
  void list_toOnlyWithoutFrom_returns400ValidationError() throws Exception {
    // to だけ指定・from なし → 同時指定必須違反 → 400 VALIDATION_ERROR
    mockMvc
        .perform(
            get("/api/resources")
                .param("to", "2025-06-02T12:00:00")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  // ---------------------------------------------------------------------------
  // POST /api/resources — 登録
  // ---------------------------------------------------------------------------

  @Test
  @WithMockAdmin
  void create_adminWithValidRequest_returns201WithResourceResponse() throws Exception {
    String body =
        """
        {
          "name": "新会議室",
          "category": "ROOM",
          "capacity": 10,
          "location": "4F",
          "requiresApproval": false,
          "isActive": true,
          "description": "新しい会議室"
        }
        """;

    mockMvc
        .perform(post("/api/resources").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value("新会議室"))
        .andExpect(jsonPath("$.category").value("ROOM"))
        .andExpect(jsonPath("$.capacity").value(10))
        .andExpect(jsonPath("$.isActive").value(true))
        .andExpect(jsonPath("$.id").exists());
  }

  @Test
  @WithMockMember
  void create_memberRequest_returns403Forbidden() throws Exception {
    String body =
        """
        {
          "name": "不正リソース",
          "category": "ROOM",
          "requiresApproval": false,
          "isActive": true
        }
        """;

    mockMvc
        .perform(post("/api/resources").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void create_withoutAuth_returns401Unauthorized() throws Exception {
    mockMvc
        .perform(
            post("/api/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"x\",\"category\":\"ROOM\",\"requiresApproval\":false,\"isActive\":true}"))
        .andExpect(status().isUnauthorized());
  }

  // ---------------------------------------------------------------------------
  // GET /api/resources/{id} — 詳細
  // ---------------------------------------------------------------------------

  @Test
  @WithMockMember
  void get_existingId_returns200WithResourceResponse() throws Exception {
    mockMvc
        .perform(get("/api/resources/" + ACTIVE_RESOURCE_ID).accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(ACTIVE_RESOURCE_ID.toString()))
        .andExpect(jsonPath("$.name").value("第1会議室"))
        .andExpect(jsonPath("$.category").value("ROOM"))
        .andExpect(jsonPath("$.isActive").value(true));
  }

  @Test
  @WithMockMember
  void get_nonExistentId_returns404NotFound() throws Exception {
    mockMvc
        .perform(get("/api/resources/" + UUID.randomUUID()).accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  // ---------------------------------------------------------------------------
  // PUT /api/resources/{id} — 更新
  // ---------------------------------------------------------------------------

  @Test
  @WithMockAdmin
  void update_adminWithValidRequest_returns200WithUpdatedResource() throws Exception {
    String body =
        """
        {
          "name": "第1会議室（改装後）",
          "category": "ROOM",
          "capacity": 12,
          "location": "3F",
          "requiresApproval": false,
          "isActive": true,
          "description": "改装済み"
        }
        """;

    mockMvc
        .perform(
            put("/api/resources/" + ACTIVE_RESOURCE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("第1会議室（改装後）"))
        .andExpect(jsonPath("$.capacity").value(12));
  }

  @Test
  @WithMockMember
  void update_memberRequest_returns403Forbidden() throws Exception {
    String body =
        """
        {
          "name": "不正更新",
          "category": "ROOM",
          "requiresApproval": false,
          "isActive": true
        }
        """;

    mockMvc
        .perform(
            put("/api/resources/" + ACTIVE_RESOURCE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isForbidden());
  }

  // ---------------------------------------------------------------------------
  // PATCH /api/resources/{id}/status — ステータス切替
  // ---------------------------------------------------------------------------

  @Test
  @WithMockAdmin
  void changeStatus_adminDeactivate_returns200WithIsActiveFalse() throws Exception {
    mockMvc
        .perform(
            patch("/api/resources/" + ACTIVE_RESOURCE_ID + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"isActive\": false}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.isActive").value(false));
  }

  @Test
  @WithMockMember
  void changeStatus_memberRequest_returns403Forbidden() throws Exception {
    mockMvc
        .perform(
            patch("/api/resources/" + ACTIVE_RESOURCE_ID + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"isActive\": false}"))
        .andExpect(status().isForbidden());
  }

  // ---------------------------------------------------------------------------
  // GET /api/resources/{id}/availability — 空き照会
  // ---------------------------------------------------------------------------

  @Test
  @WithMockMember
  void availability_occupiedPeriod_returnsOccupiedSlots() throws Exception {
    // seed した予約（10:00〜12:00）を包含する範囲で照会
    mockMvc
        .perform(
            get("/api/resources/" + ACTIVE_RESOURCE_ID + "/availability")
                .param("from", "2025-06-02T00:00:00")
                .param("to", "2025-06-02T23:59:59")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray())
        .andExpect(jsonPath("$[0].reservationId").value(RESERVATION_ID.toString()))
        .andExpect(jsonPath("$[0].startAt").exists())
        .andExpect(jsonPath("$[0].endAt").exists());
  }

  @Test
  @WithMockMember
  void availability_noOverlap_returnsEmptyArray() throws Exception {
    // 予約と隣接する範囲（非重複）
    mockMvc
        .perform(
            get("/api/resources/" + ACTIVE_RESOURCE_ID + "/availability")
                .param("from", "2025-06-02T08:00:00")
                .param("to", "2025-06-02T10:00:00")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray())
        .andExpect(jsonPath("$").isEmpty());
  }

  @Test
  @WithMockMember
  void availability_nonExistentResourceId_returns404() throws Exception {
    mockMvc
        .perform(
            get("/api/resources/" + UUID.randomUUID() + "/availability")
                .param("from", "2025-06-01T00:00:00")
                .param("to", "2025-06-01T23:59:59")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isNotFound());
  }

  @Test
  @WithMockMember
  void availability_missingFromParam_returns400ValidationError() throws Exception {
    // from パラメータ欠落（必須）→ 400 VALIDATION_ERROR（500 ではない）
    mockMvc
        .perform(
            get("/api/resources/" + ACTIVE_RESOURCE_ID + "/availability")
                .param("to", "2025-06-02T23:59:59")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  @WithMockMember
  void availability_missingBothParams_returns400ValidationError() throws Exception {
    // from・to 両方欠落 → 400 VALIDATION_ERROR（500 ではない）
    mockMvc
        .perform(
            get("/api/resources/" + ACTIVE_RESOURCE_ID + "/availability")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  // ---------------------------------------------------------------------------
  // GET /api/resources?keyword= — キーワード検索（RES-01〜04）
  // ---------------------------------------------------------------------------

  private static final UUID KW_ALPHA = UUID.fromString("20000000-0000-0000-0000-000000000001");
  private static final UUID KW_PROJECTOR = UUID.fromString("20000000-0000-0000-0000-000000000002");
  private static final UUID KW_OLD_VAN = UUID.fromString("20000000-0000-0000-0000-000000000003");
  private static final UUID KW_SPECIAL = UUID.fromString("20000000-0000-0000-0000-000000000004");
  private static final UUID KW_ROOM_A = UUID.fromString("20000000-0000-0000-0000-000000000005");
  private static final List<UUID> KW_IDS =
      List.of(KW_ALPHA, KW_PROJECTOR, KW_OLD_VAN, KW_SPECIAL, KW_ROOM_A);

  /** キーワード検索用の追加シード。名称は共通の目印 {@code ZZK} を含み、他テストのデータと区別できる。 */
  private void insertKeywordSeed() {
    insertResource(KW_ALPHA, "ZZK Room Alpha", "ROOM", true, null);
    insertResource(KW_PROJECTOR, "ZZK プロジェクター", "EQUIPMENT", true, "Meeting 用");
    insertResource(KW_OLD_VAN, "ZZK 旧車両", "VEHICLE", false, null);
    insertResource(KW_SPECIAL, "ZZK 100%_off\\", "ROOM", true, null);
    insertResource(KW_ROOM_A, "ZZK 会議室 A", "ROOM", true, "広め");
  }

  private void insertResource(
      UUID id, String name, String category, boolean active, String description) {
    jdbcTemplate.update(
        "INSERT INTO resources (id, name, category, requires_approval, is_active, description,"
            + " created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
        id,
        name,
        category,
        false,
        active,
        description,
        LocalDateTime.of(2025, 4, 1, 9, 0));
  }

  @AfterEach
  void deleteKeywordSeed() {
    KW_IDS.forEach(id -> jdbcTemplate.update("DELETE FROM resources WHERE id = ?", id));
  }

  /** 一覧 API を呼び、キーワード検索用シード（{@code KW_IDS}）のうち返ってきた ID を返す。 */
  private Set<UUID> listKeywordSeedIds(
      String keyword, String category, String from, String to, int size) throws Exception {
    MockHttpServletRequestBuilder req =
        get("/api/resources")
            .param("size", String.valueOf(size))
            .accept(MediaType.APPLICATION_JSON);
    if (keyword != null) {
      req.param("keyword", keyword);
    }
    if (category != null) {
      req.param("category", category);
    }
    if (from != null) {
      req.param("from", from).param("to", to);
    }
    String body =
        mockMvc
            .perform(req)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode content = objectMapper.readTree(body).get("content");
    Set<UUID> result = new LinkedHashSet<>();
    for (JsonNode node : content) {
      UUID id = UUID.fromString(node.get("id").asText());
      if (KW_IDS.contains(id)) {
        result.add(id);
      }
    }
    return result;
  }

  @Test
  @WithMockMember
  void list_keywordMatchesNameOnly_returnsThatResource() throws Exception {
    insertKeywordSeed();
    org.assertj.core.api.Assertions.assertThat(
            listKeywordSeedIds("room alpha", null, null, null, 200))
        .containsExactly(KW_ALPHA);
  }

  @Test
  @WithMockMember
  void list_keywordMatchesDescriptionOnly_returnsThatResource() throws Exception {
    insertKeywordSeed();
    // 名称に meeting を含むリソースは無く、KW_PROJECTOR の説明にだけ含まれる。description が null の行は例外にならない
    org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("MEETING", null, null, null, 200))
        .containsExactly(KW_PROJECTOR);
  }

  @Test
  @WithMockMember
  void list_keywordMatchesNeither_returnsNone() throws Exception {
    insertKeywordSeed();
    org.assertj.core.api.Assertions.assertThat(
            listKeywordSeedIds("zzk-none", null, null, null, 200))
        .isEmpty();
  }

  @Test
  @WithMockMember
  void list_keywordHiraganaDoesNotMatchKatakana_returnsNone() throws Exception {
    insertKeywordSeed();
    // 「プロジェクター」に対し、ひらがな「ぷろじぇくたー」は一致しない（同一視しない）
    org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("ぷろじぇくたー", null, null, null, 200))
        .isEmpty();
  }

  @Test
  @WithMockMember
  void list_keywordBlankVariants_behaveAsUnspecified() throws Exception {
    insertKeywordSeed();
    Set<UUID> unspecified = listKeywordSeedIds(null, null, null, null, 200);
    org.assertj.core.api.Assertions.assertThat(unspecified)
        .containsExactlyInAnyOrder(KW_ALPHA, KW_PROJECTOR, KW_SPECIAL, KW_ROOM_A);
    for (String blank : new String[] {"", "  ", "　", " 　 "}) {
      org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds(blank, null, null, null, 200))
          .as("keyword=[%s]", blank)
          .isEqualTo(unspecified);
    }
  }

  @Test
  @WithMockMember
  void list_keywordWithSurroundingFullWidthSpaces_sameAsWithout() throws Exception {
    insertKeywordSeed();
    Set<UUID> plain = listKeywordSeedIds("ZZK Room Alpha", null, null, null, 200);
    org.assertj.core.api.Assertions.assertThat(
            listKeywordSeedIds("　ZZK Room Alpha　", null, null, null, 200))
        .isEqualTo(plain)
        .containsExactly(KW_ALPHA);
  }

  @Test
  @WithMockMember
  void list_keywordWithLikeWildcards_treatedAsLiteralCharacters() throws Exception {
    insertKeywordSeed();
    // % / _ / \ は通常の文字。これらを名称に持つ KW_SPECIAL だけが一致し、全件にはならない
    for (String k : new String[] {"%", "_", "\\", "100%_off\\"}) {
      org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds(k, null, null, null, 200))
          .as("keyword=[%s]", k)
          .containsExactly(KW_SPECIAL);
    }
  }

  @Test
  @WithMockMember
  void list_keywordWithMultipleWords_isOneString() throws Exception {
    insertKeywordSeed();
    org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("会議室 A", null, null, null, 200))
        .containsExactly(KW_ROOM_A);
    // 語順を入れ替えた文字列は連続一致しないためヒットしない
    org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("A 会議室", null, null, null, 200))
        .isEmpty();
  }

  @Test
  @WithMockMember
  void list_keywordWithCategory_isAndCondition() throws Exception {
    insertKeywordSeed();
    org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("ZZK", "ROOM", null, null, 200))
        .containsExactlyInAnyOrder(KW_ALPHA, KW_SPECIAL, KW_ROOM_A);
    org.assertj.core.api.Assertions.assertThat(
            listKeywordSeedIds("プロジェクター", "ROOM", null, null, 200))
        .isEmpty();
  }

  @Test
  @WithMockMember
  void list_keywordWithTimeRange_excludesOccupiedAndNonMatching() throws Exception {
    insertKeywordSeed();
    // seed の予約は ACTIVE_RESOURCE_ID（第1会議室）のみ占有。keyword に一致しない第1会議室は含まれない
    org.assertj.core.api.Assertions.assertThat(
            listKeywordSeedIds("ZZK Room", null, "2025-06-02T09:00:00", "2025-06-02T11:00:00", 200))
        .containsExactly(KW_ALPHA);
    org.assertj.core.api.Assertions.assertThat(
            listKeywordSeedIds(
                "プロジェクター", "ROOM", "2025-06-02T09:00:00", "2025-06-02T11:00:00", 200))
        .isEmpty();
  }

  @Test
  @WithMockMember
  void list_keywordAsMember_doesNotReturnInactive() throws Exception {
    insertKeywordSeed();
    org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("旧車両", null, null, null, 200))
        .isEmpty();
  }

  @Test
  @WithMockAdmin
  void list_keywordAsAdmin_returnsInactiveToo() throws Exception {
    insertKeywordSeed();
    org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("旧車両", null, null, null, 200))
        .containsExactly(KW_OLD_VAN);
  }

  @Test
  @WithMockMember
  void list_keywordWithPaging_totalElementsIsFilteredCount() throws Exception {
    insertKeywordSeed();
    // ROOM かつ ZZK は 3 件（KW_ALPHA / KW_SPECIAL / KW_ROOM_A）
    mockMvc
        .perform(
            get("/api/resources")
                .param("keyword", "ZZK")
                .param("category", "ROOM")
                .param("size", "1")
                .param("page", "2")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.totalPages").value(3))
        .andExpect(jsonPath("$.content.length()").value(1));
  }

  // ---- 経路間の一貫性（keyword なしの派生クエリ経路と keyword ありの Specification 経路） ----

  private void assertPathsAgree(boolean withTimeRange) throws Exception {
    insertKeywordSeed();
    String from = withTimeRange ? "2025-06-02T09:00:00" : null;
    String to = withTimeRange ? "2025-06-02T11:00:00" : null;
    for (String category : new String[] {null, "ROOM", "EQUIPMENT", "VEHICLE"}) {
      // 全シードに共通する語 ZZK を指定した結果が、keyword なしの結果と一致する
      org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("ZZK", category, from, to, 200))
          .as("category=%s timeRange=%s", category, withTimeRange)
          .isEqualTo(listKeywordSeedIds(null, category, from, to, 200));
    }
  }

  @Test
  @WithMockMember
  void list_memberKeywordPathAgreesWithDerivedQueryPath() throws Exception {
    assertPathsAgree(false);
  }

  @Test
  @WithMockAdmin
  void list_adminKeywordPathAgreesWithDerivedQueryPath() throws Exception {
    assertPathsAgree(false);
  }

  @Test
  @WithMockMember
  void list_memberKeywordPathAgreesWithDerivedQueryPathWithTimeRange() throws Exception {
    assertPathsAgree(true);
  }

  @Test
  @WithMockAdmin
  void list_adminKeywordPathAgreesWithDerivedQueryPathWithTimeRange() throws Exception {
    assertPathsAgree(true);
  }

  @Test
  @WithMockAdmin
  void list_keywordPathAndDerivedQueryPathAgreeOnPagingTotals() throws Exception {
    insertKeywordSeed();
    // 他テストのデータ有無に依存しないよう、ZZK を含むリソースだけに揃えられるカテゴリ別 totalElements を比較する
    // keyword 経路（ZZK 一致のみ）と、同じ件数を派生クエリ経路の ID 集合から数えた値が一致すること
    Set<UUID> viaDerived = listKeywordSeedIds(null, null, null, null, 200);
    mockMvc
        .perform(
            get("/api/resources")
                .param("keyword", "ZZK")
                .param("size", "1")
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(viaDerived.size()))
        .andExpect(jsonPath("$.totalPages").value(viaDerived.size()));
  }

  // ---- 予約と keyword の併用（実 DB）：占有されたリソースの除外と、ページングの経路間一貫性 ----

  private static final String FROM = "2025-06-02T09:00:00";
  private static final String TO = "2025-06-02T11:00:00";
  private static final List<UUID> KW_RESERVATION_IDS =
      List.of(
          UUID.fromString("20000000-0000-0000-0000-0000000000a1"),
          UUID.fromString("20000000-0000-0000-0000-0000000000a2"),
          UUID.fromString("20000000-0000-0000-0000-0000000000a3"));

  /**
   * 検索語に一致するリソースへ予約を付ける（10:00〜12:00）。KW_ALPHA は APPROVED、KW_SPECIAL は PENDING で占有される。 KW_ROOM_A の
   * REJECTED は占有に数えない。
   */
  private void insertKeywordReservations() {
    insertReservation(KW_RESERVATION_IDS.get(0), KW_ALPHA, "APPROVED");
    insertReservation(KW_RESERVATION_IDS.get(1), KW_SPECIAL, "PENDING");
    insertReservation(KW_RESERVATION_IDS.get(2), KW_ROOM_A, "REJECTED");
  }

  private void insertReservation(UUID id, UUID resourceId, String status) {
    jdbcTemplate.update(
        "INSERT INTO reservations"
            + " (id, resource_id, requester_id, start_at, end_at, purpose, status, created_at,"
            + " updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        id,
        resourceId,
        USER_ID,
        RESERVATION_START,
        RESERVATION_END,
        "keyword テスト用予約",
        status,
        LocalDateTime.of(2025, 4, 1, 9, 0),
        LocalDateTime.of(2025, 4, 1, 9, 0));
  }

  private void deleteKeywordReservations() {
    KW_RESERVATION_IDS.forEach(
        id -> jdbcTemplate.update("DELETE FROM reservations WHERE id = ?", id));
  }

  /** 全ページを辿って得たシード ID（返却順を保持）と、1 ページ目の totalElements / totalPages。 */
  private record Walk(List<UUID> ids, long totalElements, int totalPages) {}

  /** 一覧 API を 1 ページ分呼ぶ。期間指定ありなら from / to を必ず付ける。 */
  private JsonNode fetchPage(
      String keyword, String category, String from, String to, int size, int page, String sort)
      throws Exception {
    MockHttpServletRequestBuilder req =
        get("/api/resources")
            .param("size", String.valueOf(size))
            .param("page", String.valueOf(page))
            .accept(MediaType.APPLICATION_JSON);
    if (keyword != null) {
      req.param("keyword", keyword);
    }
    if (category != null) {
      req.param("category", category);
    }
    if (from != null) {
      req.param("from", from).param("to", to);
    }
    if (sort != null) {
      req.param("sort", sort);
    }
    String body =
        mockMvc
            .perform(req)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return objectMapper.readTree(body);
  }

  private Walk walkPages(
      String keyword, String category, String from, String to, int size, String sort)
      throws Exception {
    List<UUID> ids = new java.util.ArrayList<>();
    long totalElements = -1;
    int totalPages = 0;
    int page = 0;
    do {
      JsonNode root = fetchPage(keyword, category, from, to, size, page, sort);
      if (page == 0) {
        totalElements = root.get("totalElements").asLong();
        totalPages = root.get("totalPages").asInt();
      }
      for (JsonNode node : root.get("content")) {
        UUID id = UUID.fromString(node.get("id").asText());
        if (KW_IDS.contains(id)) {
          ids.add(id);
        }
      }
      page++;
    } while (page < totalPages);
    return new Walk(ids, totalElements, totalPages);
  }

  @Test
  @WithMockMember
  void list_keywordMatchingOccupiedResourceWithTimeRange_isExcluded() throws Exception {
    insertKeywordSeed();
    insertKeywordReservations();
    try {
      // KW_ALPHA は keyword に一致するが、期間内に APPROVED 予約があるため除外される
      org.assertj.core.api.Assertions.assertThat(
              listKeywordSeedIds("ZZK Room Alpha", null, FROM, TO, 200))
          .isEmpty();
      // 予約と重ならない期間なら、同じ keyword でヒットする
      org.assertj.core.api.Assertions.assertThat(
              listKeywordSeedIds(
                  "ZZK Room Alpha", null, "2025-06-02T12:00:00", "2025-06-02T13:00:00", 200))
          .containsExactly(KW_ALPHA);
      // PENDING は占有、REJECTED は占有ではない。MEMBER には inactive の KW_OLD_VAN は出ない
      org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("ZZK", null, FROM, TO, 200))
          .containsExactlyInAnyOrder(KW_PROJECTOR, KW_ROOM_A);
    } finally {
      deleteKeywordReservations();
    }
  }

  @Test
  @WithMockAdmin
  void list_adminKeywordMatchingOccupiedResourceWithTimeRange_isExcluded() throws Exception {
    insertKeywordSeed();
    insertKeywordReservations();
    try {
      org.assertj.core.api.Assertions.assertThat(listKeywordSeedIds("ZZK", null, FROM, TO, 200))
          .containsExactlyInAnyOrder(KW_PROJECTOR, KW_OLD_VAN, KW_ROOM_A);
    } finally {
      deleteKeywordReservations();
    }
  }

  private void assertWalksAgree(boolean withTimeRange, Set<UUID> expected) throws Exception {
    insertKeywordSeed();
    insertKeywordReservations();
    try {
      String from = withTimeRange ? FROM : null;
      String to = withTimeRange ? TO : null;
      Walk keywordPath = walkPages("ZZK", null, from, to, 1, null);
      // keyword 経路：totalElements は絞り込み後の件数、size=1 なのでページ数も件数と一致
      org.assertj.core.api.Assertions.assertThat(keywordPath.ids())
          .containsExactlyInAnyOrderElementsOf(expected);
      org.assertj.core.api.Assertions.assertThat(keywordPath.totalElements())
          .isEqualTo(expected.size());
      org.assertj.core.api.Assertions.assertThat(keywordPath.totalPages())
          .isEqualTo(expected.size());
      // keyword なしの派生クエリ経路を size=1 で全ページ辿ると、シード分は同じ集合になる
      Walk derivedPath = walkPages(null, null, from, to, 1, null);
      org.assertj.core.api.Assertions.assertThat(derivedPath.ids())
          .containsExactlyInAnyOrderElementsOf(keywordPath.ids());
      // 他テストのデータが残っていても、keyword なし経路の totalElements は keyword 経路以上
      org.assertj.core.api.Assertions.assertThat(derivedPath.totalElements())
          .isGreaterThanOrEqualTo(keywordPath.totalElements());
      // 範囲外のページは空で、totalElements は変わらない（期間指定ありなら from / to も渡す）
      JsonNode outOfRange = fetchPage("ZZK", null, from, to, 1, expected.size(), null);
      org.assertj.core.api.Assertions.assertThat(outOfRange.get("content")).isEmpty();
      org.assertj.core.api.Assertions.assertThat(outOfRange.get("totalElements").asLong())
          .isEqualTo(expected.size());
    } finally {
      deleteKeywordReservations();
    }
  }

  @Test
  @WithMockMember
  void list_memberPagingWithTimeRange_keywordPathAgreesWithDerivedPath() throws Exception {
    assertWalksAgree(true, Set.of(KW_PROJECTOR, KW_ROOM_A));
  }

  @Test
  @WithMockAdmin
  void list_adminPagingWithTimeRange_keywordPathAgreesWithDerivedPath() throws Exception {
    assertWalksAgree(true, Set.of(KW_PROJECTOR, KW_OLD_VAN, KW_ROOM_A));
  }

  @Test
  @WithMockMember
  void list_memberPagingWithoutTimeRange_keywordPathAgreesWithDerivedPath() throws Exception {
    // 期間なし：予約は無関係なので active の 4 件
    assertWalksAgree(false, Set.of(KW_ALPHA, KW_PROJECTOR, KW_SPECIAL, KW_ROOM_A));
  }

  @Test
  @WithMockAdmin
  void list_adminPagingWithoutTimeRange_keywordPathAgreesWithDerivedPath() throws Exception {
    assertWalksAgree(false, Set.copyOf(KW_IDS));
  }

  /** 明示ソート（sort=name）を付けたとき、ページごとの ID の並びが両経路で一致する。 */
  private void assertSortedOrderAgrees(int expectedCount) throws Exception {
    insertKeywordSeed();
    for (String sort : new String[] {"name,asc", "name,desc"}) {
      Walk keywordPath = walkPages("ZZK", null, null, null, 1, sort);
      Walk derivedPath = walkPages(null, null, null, null, 1, sort);
      org.assertj.core.api.Assertions.assertThat(keywordPath.ids())
          .as("sort=%s", sort)
          .hasSize(expectedCount)
          .containsExactlyElementsOf(derivedPath.ids());
    }
    // 昇順と降順は逆順になる
    Walk asc = walkPages("ZZK", null, null, null, 1, "name,asc");
    Walk desc = walkPages("ZZK", null, null, null, 1, "name,desc");
    List<UUID> reversed = new java.util.ArrayList<>(asc.ids());
    java.util.Collections.reverse(reversed);
    org.assertj.core.api.Assertions.assertThat(desc.ids()).containsExactlyElementsOf(reversed);
  }

  @Test
  @WithMockMember
  void list_memberExplicitSort_pageOrderAgreesBetweenPaths() throws Exception {
    assertSortedOrderAgrees(4);
  }

  @Test
  @WithMockAdmin
  void list_adminExplicitSort_pageOrderAgreesBetweenPaths() throws Exception {
    assertSortedOrderAgrees(5);
  }

  // ---------------------------------------------------------------------------
  // RegisteredUserInterceptor — 未登録ユーザーの 401 保証（api-spec.md §認証方式）
  // ---------------------------------------------------------------------------

  @Test
  @WithMockMember(sub = "unregistered-sub")
  void list_unregisteredUser_returns401() throws Exception {
    // "unregistered-sub" は @BeforeEach で users テーブルに挿入されないため、
    // RegisteredUserInterceptor が UnregisteredUserException をスローして 401 を返す。
    // （修正前は @CurrentUser を持たない GET /api/resources では DB 未登録ユーザーが通過していた）
    mockMvc
        .perform(get("/api/resources").accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }
}
