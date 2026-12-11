package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * {@link ResourceSpecifications} を実際の DB（H2、test プロファイル）に対して検証する Repository 層のテスト。
 *
 * <p>Mockito のサービステストでは {@code Specification} の絞り込み結果を検証できないため、 {@link ResourceRepository} 経由で SQL
 * を実行して確認する。構成は {@code ResourceControllerTest} と同じ （{@code @SpringBootTest} + test プロファイル、{@link
 * JdbcTemplate} でシード投入）。
 *
 * <p>H2 コンテキストは他のテストと共有されるため、シードは本テスト専用の固定 ID とし、 結果は本テストが投入した ID だけに絞って比較する。
 */
@SpringBootTest
@ActiveProfiles("test")
class ResourceSpecificationsTest {

  private static final UUID ALPHA_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
  private static final UUID BETA_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
  private static final UUID PERCENT_ID = UUID.fromString("20000000-0000-0000-0000-000000000003");
  private static final UUID HIDDEN_ID = UUID.fromString("20000000-0000-0000-0000-000000000004");
  private static final UUID PLAIN_ID = UUID.fromString("20000000-0000-0000-0000-000000000005");

  private static final Set<UUID> SEED_IDS =
      Set.of(ALPHA_ID, BETA_ID, PERCENT_ID, HIDDEN_ID, PLAIN_ID);

  /** 空白のみ（半角・全角・混在）のキーワード。 */
  private static final List<String> BLANK_KEYWORDS = List.of("", " ", "   ", "　", " 　 ");

  @Autowired private ResourceRepository resourceRepository;
  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void insertSeedData() {
    // ALPHA : 会議室・有効・説明に英字を含む
    insert(ALPHA_ID, "ZQ-Alpha 会議室", "ROOM", true, "プロジェクター完備 Projector");
    // BETA  : 備品・有効・説明が null
    insert(BETA_ID, "ZQ-Beta 備品", "EQUIPMENT", true, null);
    // PERCENT: 名称に % を含む・説明に _ を含む
    insert(PERCENT_ID, "ZQ-Gamma 100%対応", "ROOM", true, "ZQ_under");
    // HIDDEN: 無効（inactive）・説明のみにキーワードがある
    insert(HIDDEN_ID, "ZQ-Delta 旧会議室", "ROOM", false, "Hidden Keyword");
    // PLAIN : ワイルドカードとして働いた場合だけ 100% / ZQ_under に一致してしまう行
    insert(PLAIN_ID, "ZQ-Epsilon 1005号", "EQUIPMENT", true, "ZQXunder");
  }

  @AfterEach
  void deleteSeedData() {
    for (UUID id : SEED_IDS) {
      jdbcTemplate.update("DELETE FROM resources WHERE id = ?", id);
    }
  }

  private void insert(UUID id, String name, String category, boolean active, String description) {
    jdbcTemplate.update(
        "INSERT INTO resources"
            + " (id, name, category, requires_approval, is_active, description, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
        id,
        name,
        category,
        false,
        active,
        description,
        LocalDateTime.of(2025, 4, 1, 9, 0));
  }

  /** 検索結果のうち、本テストが投入した行の ID だけを返す。 */
  private Set<UUID> search(ResourceCategory category, boolean activeOnly, String keyword) {
    return resourceRepository
        .findAll(ResourceSpecifications.search(category, activeOnly, keyword))
        .stream()
        .map(Resource::getId)
        .filter(SEED_IDS::contains)
        .collect(Collectors.toSet());
  }

  // ---- FR-01：名称・説明文への部分一致 ----

  @Test
  void keyword_matchesName() {
    assertThat(search(null, false, "ZQ-Beta")).containsExactlyInAnyOrder(BETA_ID);
  }

  @Test
  void keyword_matchesDescription() {
    assertThat(search(null, false, "プロジェクター")).containsExactlyInAnyOrder(ALPHA_ID);
  }

  @Test
  void keyword_matchesPartially() {
    assertThat(search(null, false, "Gamma")).containsExactlyInAnyOrder(PERCENT_ID);
  }

  @Test
  void keyword_noMatch_returnsEmpty() {
    assertThat(search(null, false, "ZQ-存在しない語")).isEmpty();
  }

  // ---- FR-02：大文字・小文字を区別しない ----

  @Test
  void keyword_isCaseInsensitive_forName() {
    assertThat(search(null, false, "zq-alpha")).containsExactlyInAnyOrder(ALPHA_ID);
    assertThat(search(null, false, "ZQ-ALPHA")).containsExactlyInAnyOrder(ALPHA_ID);
  }

  @Test
  void keyword_isCaseInsensitive_forDescription() {
    assertThat(search(null, false, "PROJECTOR")).containsExactlyInAnyOrder(ALPHA_ID);
    assertThat(search(null, false, "projector")).containsExactlyInAnyOrder(ALPHA_ID);
  }

  // ---- description が null でもエラーにならない ----

  @Test
  void keyword_withNullDescriptionRow_doesNotFailAndMatchesByNameOnly() {
    // BETA は description が null。他の行の説明文にだけある語で検索してもエラーにならず、BETA は含まれない
    assertThat(search(null, false, "Hidden")).containsExactlyInAnyOrder(HIDDEN_ID);
    // BETA は名称では一致する
    assertThat(search(null, false, "備品")).containsExactlyInAnyOrder(BETA_ID);
  }

  // ---- FR-04：カテゴリとの AND ----

  @Test
  void keywordAndCategory_areCombinedWithAnd() {
    // ZQ- を含む行のうち ROOM は ALPHA・PERCENT・HIDDEN、EQUIPMENT は BETA・PLAIN
    assertThat(search(null, false, "ZQ-"))
        .containsExactlyInAnyOrder(ALPHA_ID, BETA_ID, PERCENT_ID, HIDDEN_ID, PLAIN_ID);
    assertThat(search(ResourceCategory.ROOM, false, "ZQ-"))
        .containsExactlyInAnyOrder(ALPHA_ID, PERCENT_ID, HIDDEN_ID);
    assertThat(search(ResourceCategory.EQUIPMENT, false, "ZQ-"))
        .containsExactlyInAnyOrder(BETA_ID, PLAIN_ID);
  }

  @Test
  void keywordAndCategory_noIntersection_returnsEmpty() {
    // "備品" は EQUIPMENT の BETA にしか無いので ROOM との AND は空になる
    assertThat(search(ResourceCategory.ROOM, false, "備品")).isEmpty();
  }

  // ---- % と _ のリテラル検索 ----

  @Test
  void keyword_percent_isTreatedAsLiteral() {
    // "100%" がワイルドカードなら "1005号" の PLAIN にも一致してしまう
    assertThat(search(null, false, "100%")).containsExactlyInAnyOrder(PERCENT_ID);
  }

  @Test
  void keyword_percentOnly_matchesOnlyRowsContainingPercent() {
    assertThat(search(null, false, "%")).containsExactlyInAnyOrder(PERCENT_ID);
  }

  @Test
  void keyword_underscore_isTreatedAsLiteral() {
    // "ZQ_under" がワイルドカードなら "ZQXunder" の PLAIN にも一致してしまう
    assertThat(search(null, false, "ZQ_under")).containsExactlyInAnyOrder(PERCENT_ID);
  }

  @Test
  void keyword_backslash_isTreatedAsLiteralAndDoesNotFail() {
    assertThat(search(null, false, "\\")).isEmpty();
  }

  // ---- 半角・全角スペースの扱い ----

  @Test
  void keyword_blank_isTreatedAsUnspecified() {
    Set<UUID> unspecified = search(null, false, null);
    assertThat(unspecified)
        .containsExactlyInAnyOrder(ALPHA_ID, BETA_ID, PERCENT_ID, HIDDEN_ID, PLAIN_ID);
    for (String blank : BLANK_KEYWORDS) {
      assertThat(search(null, false, blank)).as("keyword=[%s]", blank).isEqualTo(unspecified);
    }
  }

  @Test
  void keyword_surroundingSpaces_areStripped() {
    assertThat(search(null, false, "  ZQ-Beta ")).containsExactlyInAnyOrder(BETA_ID);
    assertThat(search(null, false, "　ZQ-Beta　")).containsExactlyInAnyOrder(BETA_ID);
  }

  @Test
  void normalizeKeyword_returnsNullForBlankAndStripsOthers() {
    assertThat(ResourceSpecifications.normalizeKeyword(null)).isNull();
    for (String blank : BLANK_KEYWORDS) {
      assertThat(ResourceSpecifications.normalizeKeyword(blank)).as("[%s]", blank).isNull();
    }
    assertThat(ResourceSpecifications.normalizeKeyword("　会議 室 ")).isEqualTo("会議 室");
  }

  // ---- FR-06：ADMIN / 一般ユーザーの active 出し分け ----

  @Test
  void keyword_adminSeesInactive_memberDoesNot() {
    // activeOnly=false が ADMIN、true が MEMBER / APPROVER
    assertThat(search(null, false, "Hidden")).containsExactlyInAnyOrder(HIDDEN_ID);
    assertThat(search(null, true, "Hidden")).isEmpty();
  }

  @Test
  void keyword_memberResultsExcludeInactiveRows() {
    assertThat(search(null, true, "ZQ-"))
        .containsExactlyInAnyOrder(ALPHA_ID, BETA_ID, PERCENT_ID, PLAIN_ID);
  }

  // ---- FR-05：keyword 未指定は従来どおり ----

  @Test
  void noKeyword_keepsExistingBehavior() {
    assertThat(search(null, false, null))
        .containsExactlyInAnyOrder(ALPHA_ID, BETA_ID, PERCENT_ID, HIDDEN_ID, PLAIN_ID);
    assertThat(search(null, true, null))
        .containsExactlyInAnyOrder(ALPHA_ID, BETA_ID, PERCENT_ID, PLAIN_ID);
    assertThat(search(ResourceCategory.EQUIPMENT, true, null))
        .containsExactlyInAnyOrder(BETA_ID, PLAIN_ID);
  }
}
