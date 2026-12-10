package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * {@link ResourceSpecifications} の検索条件を H2（PostgreSQL モード）で実行して検証する。
 *
 * <p>Mockito ではリポジトリをモックするため、LIKE の一致・大文字小文字・エスケープ・NULL の {@code description} は 実際の DB でしか確認できない。
 * テストデータは {@link JdbcTemplate} で直接挿入・削除する（{@code ResourceControllerTest} と同じ方式）。
 *
 * <p>テスト命名規約（ADR-018）: {@code methodName_condition_expectedBehavior}
 */
@SpringBootTest
@ActiveProfiles("test")
class ResourceSpecificationsTest {

  @Autowired private ResourceRepository resourceRepository;
  @Autowired private JdbcTemplate jdbcTemplate;

  private final List<UUID> insertedIds = new ArrayList<>();

  @AfterEach
  void deleteSeedData() {
    insertedIds.forEach(id -> jdbcTemplate.update("DELETE FROM resources WHERE id = ?", id));
    insertedIds.clear();
  }

  /** リソースを 1 件挿入し、そのリソース名を返す。 */
  private String insert(String name, String category, boolean isActive, String description) {
    UUID id = UUID.randomUUID();
    insertedIds.add(id);
    jdbcTemplate.update(
        "INSERT INTO resources"
            + " (id, name, category, requires_approval, is_active, description, created_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
        id,
        name,
        category,
        false,
        isActive,
        description,
        LocalDateTime.of(2025, 4, 1, 9, 0));
    return name;
  }

  /** 挿入したリソースのうち、条件に一致したものの名前を返す（他のテストのデータに影響されない）。 */
  private List<String> matchedNames(Specification<Resource> spec) {
    return resourceRepository.findAll(spec).stream()
        .filter(r -> insertedIds.contains(r.getId()))
        .map(Resource::getName)
        .toList();
  }

  @Nested
  class MatchesKeyword {

    @Test
    void matchesKeyword_nameContainsKeyword_matches() {
      insert("第1会議室", "ROOM", true, null);
      insert("社用車A", "VEHICLE", true, null);

      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("会議")))
          .containsExactly("第1会議室");
    }

    @Test
    void matchesKeyword_descriptionContainsKeyword_matches() {
      insert("第1会議室", "ROOM", true, "4K プロジェクター完備");
      insert("第2会議室", "ROOM", true, "ホワイトボードのみ");

      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("プロジェクター")))
          .containsExactly("第1会議室");
    }

    @Test
    void matchesKeyword_differentCase_matchesIgnoringCase() {
      insert("Projector-Room", "ROOM", true, null);
      insert("Desk", "EQUIPMENT", true, "Portable PROJECTOR");
      insert("Chair", "EQUIPMENT", true, null);

      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("pRoJeCtOr")))
          .containsExactlyInAnyOrder("Projector-Room", "Desk");
    }

    @Test
    void matchesKeyword_nullDescriptionAndNameMatches_matches() {
      insert("会議室X", "ROOM", true, null);

      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("会議室X")))
          .containsExactly("会議室X");
    }

    @Test
    void matchesKeyword_nullDescriptionAndNameDoesNotMatch_doesNotMatch() {
      insert("会議室Y", "ROOM", true, null);

      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("存在しない語"))).isEmpty();
    }

    @Test
    void matchesKeyword_surroundingWhitespace_isTrimmed() {
      insert("第1会議室", "ROOM", true, null);

      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("  会議  ")))
          .containsExactly("第1会議室");
    }

    @Test
    void matchesKeyword_keywordWithSpace_treatedAsSinglePattern() {
      insert("big room", "ROOM", true, null);
      insert("big", "ROOM", true, "room");

      // 「big room」全体が 1 つのパターン。語に分割しないので、名前に連続して含む 1 件だけが一致する
      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("big room")))
          .containsExactly("big room");
    }

    @Test
    void matchesKeyword_blankOrNull_isUnrestricted() {
      insert("会議室A", "ROOM", true, null);
      insert("社用車B", "VEHICLE", true, null);

      assertThat(matchedNames(ResourceSpecifications.matchesKeyword(null))).hasSize(2);
      assertThat(matchedNames(ResourceSpecifications.matchesKeyword(""))).hasSize(2);
      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("   "))).hasSize(2);
    }

    @Test
    void matchesKeyword_percentSign_matchesLiteralPercentOnly() {
      insert("割引50%対象", "EQUIPMENT", true, null);
      insert("割引50円対象", "EQUIPMENT", true, null);

      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("%")))
          .containsExactly("割引50%対象");
    }

    @Test
    void matchesKeyword_underscore_matchesLiteralUnderscoreOnly() {
      insert("room_1", "ROOM", true, null);
      insert("roomA1", "ROOM", true, null);

      // エスケープしないと「_」が任意の 1 文字に一致し、roomA1 も残ってしまう
      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("room_1")))
          .containsExactly("room_1");
    }

    @Test
    void matchesKeyword_backslash_matchesLiteralBackslashOnly() {
      insert("C:\\share", "EQUIPMENT", true, null);
      insert("C:share", "EQUIPMENT", true, null);

      assertThat(matchedNames(ResourceSpecifications.matchesKeyword("C:\\s")))
          .containsExactly("C:\\share");
    }
  }

  @Nested
  class Combination {

    @Test
    void and_categoryAndKeyword_bothMustMatch() {
      insert("会議用モニター", "EQUIPMENT", true, null);
      insert("第1会議室", "ROOM", true, null);

      Specification<Resource> spec =
          ResourceSpecifications.hasCategory(ResourceCategory.ROOM)
              .and(ResourceSpecifications.matchesKeyword("会議"));

      assertThat(matchedNames(spec)).containsExactly("第1会議室");
    }

    @Test
    void and_activeOnlyAndKeyword_excludesInactive() {
      insert("会議室（有効）", "ROOM", true, null);
      insert("会議室（無効）", "ROOM", false, null);

      Specification<Resource> member =
          ResourceSpecifications.matchesKeyword("会議室").and(ResourceSpecifications.activeOnly());
      Specification<Resource> admin = ResourceSpecifications.matchesKeyword("会議室");

      assertThat(matchedNames(member)).containsExactly("会議室（有効）");
      assertThat(matchedNames(admin)).containsExactlyInAnyOrder("会議室（有効）", "会議室（無効）");
    }

    @Test
    void hasCategory_null_isUnrestricted() {
      insert("会議室A", "ROOM", true, null);
      insert("社用車B", "VEHICLE", true, null);

      assertThat(matchedNames(ResourceSpecifications.hasCategory(null))).hasSize(2);
    }
  }
}
