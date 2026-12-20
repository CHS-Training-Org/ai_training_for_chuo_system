package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link ResourceSpecifications} のテスト（H2 の実 DB で SQL の実体まで検証する）。
 *
 * <p>Service の単体テストは Repository をモックするため、LIKE のエスケープや大文字小文字の扱いは ここで確認する。 テストごとにロールバックされ、
 * 検証は自分が投入したリソースだけを対象にする（他のテストが残したデータに左右されない）。
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ResourceSpecificationsTest {

  @PersistenceContext private EntityManager em;

  private Resource meetingRoom; // ROOM / active / name に「会議室」
  private Resource projector; // EQUIPMENT / active / description に「会議室」、name に無し
  private Resource oldRoom; // ROOM / inactive / name に「会議室」
  private Resource van; // VEHICLE / active / description null

  /** このテストで投入したリソースの ID（他のテストが残したデータを結果から除くために使う）。 */
  private final Set<UUID> seededIds = new HashSet<>();

  @BeforeEach
  void seed() {
    meetingRoom = persist("第1会議室 A", ResourceCategory.ROOM, true, "プロジェクター完備", "3F 北側");
    projector = persist("プロジェクター", ResourceCategory.EQUIPMENT, true, "会議室で使う 4K 対応", "備品棚");
    oldRoom = persist("旧会議室", ResourceCategory.ROOM, false, "改装前", "1F");
    van = persist("社用車 Van", ResourceCategory.VEHICLE, true, null, "駐車場");
  }

  private Resource persist(
      String name, ResourceCategory category, boolean active, String description, String location) {
    Resource r = Resource.create(name, category, null, location, false, active, description);
    em.persist(r);
    em.flush();
    seededIds.add(r.getId());
    return r;
  }

  /** 仕様を実行し、シードしたリソースのうち該当したものの名前を返す。 */
  private List<String> search(Specification<Resource> spec) {
    CriteriaBuilder cb = em.getCriteriaBuilder();
    CriteriaQuery<Resource> query = cb.createQuery(Resource.class);
    Root<Resource> root = query.from(Resource.class);
    query.select(root).where(spec.toPredicate(root, query, cb));
    return em.createQuery(query).getResultList().stream()
        .filter(r -> seededIds.contains(r.getId()))
        .map(Resource::getName)
        .sorted()
        .toList();
  }

  private List<String> searchKeyword(String keyword) {
    return search(ResourceSpecifications.search(null, keyword, false));
  }

  @Nested
  class Keyword {

    @Test
    void nameOnlyMatch_returnsResource() {
      assertThat(searchKeyword("社用車")).containsExactly("社用車 Van");
    }

    @Test
    void descriptionOnlyMatch_returnsResource() {
      // 「4K」は projector の description にだけ含まれる
      assertThat(searchKeyword("4K")).containsExactly("プロジェクター");
    }

    @Test
    void matchesNameOrDescription_returnsBoth() {
      // 「会議室」は meetingRoom・oldRoom の name と projector の description に含まれる
      assertThat(searchKeyword("会議室")).containsExactly("プロジェクター", "旧会議室", "第1会議室 A");
    }

    @Test
    void noMatch_returnsEmpty() {
      assertThat(searchKeyword("存在しない語")).isEmpty();
    }

    @Test
    void locationIsNotSearched() {
      // 「北側」は meetingRoom の location にだけ含まれる
      assertThat(searchKeyword("北側")).isEmpty();
    }

    @Test
    void nullDescription_doesNotThrowAndMatchesByName() {
      assertThat(searchKeyword("van")).containsExactly("社用車 Van");
    }
  }

  @Nested
  class CaseAndCharacterWidth {

    @Test
    void asciiCaseIsIgnored_bothDirections() {
      assertThat(searchKeyword("VAN")).containsExactly("社用車 Van");
      assertThat(searchKeyword("van")).containsExactly("社用車 Van");
      assertThat(searchKeyword("vAn")).containsExactly("社用車 Van");
    }

    @Test
    void hiraganaAndKatakanaAreNotEquated() {
      persist("ミーティング用ボード", ResourceCategory.EQUIPMENT, true, null, null);
      assertThat(searchKeyword("ミーティング")).hasSize(1);
      assertThat(searchKeyword("みーてぃんぐ")).isEmpty();
    }

    @Test
    void fullWidthAndHalfWidthAreNotEquated() {
      persist("ＲＯＯＭ全角", ResourceCategory.ROOM, true, null, null);
      assertThat(searchKeyword("room")).isEmpty();
      assertThat(searchKeyword("ＲＯＯＭ")).hasSize(1);
    }
  }

  @Nested
  class SpecialCharacters {

    @BeforeEach
    void seedSpecial() {
      persist("100% 稼働", ResourceCategory.EQUIPMENT, true, null, null);
      persist("A_B 台", ResourceCategory.EQUIPMENT, true, null, null);
      persist("AxB 台", ResourceCategory.EQUIPMENT, true, null, null);
      persist("C:\\tmp 台", ResourceCategory.EQUIPMENT, true, null, null);
    }

    @Test
    void percent_isLiteral() {
      assertThat(searchKeyword("%")).containsExactly("100% 稼働");
    }

    @Test
    void underscore_isLiteralNotSingleCharWildcard() {
      // 「A_B」がワイルドカードなら「AxB 台」にも一致してしまう
      assertThat(searchKeyword("A_B")).containsExactly("A_B 台");
      assertThat(searchKeyword("_")).containsExactly("A_B 台");
    }

    @Test
    void backslash_isLiteral() {
      assertThat(searchKeyword("\\")).containsExactly("C:\\tmp 台");
      assertThat(searchKeyword("c:\\tmp")).containsExactly("C:\\tmp 台");
    }
  }

  @Nested
  class WordsAreOneString {

    @Test
    void phrase_matchesOnlyWhenContiguousInOrder() {
      assertThat(searchKeyword("会議室 A")).containsExactly("第1会議室 A");
    }

    @Test
    void reversedWords_doNotMatch() {
      assertThat(searchKeyword("A 会議室")).isEmpty();
    }

    @Test
    void wordsNotContiguous_doNotMatch() {
      // 「第1」と「A」は両方 name に含まれるが、連続していないので一致しない
      assertThat(searchKeyword("第1 A")).isEmpty();
    }
  }

  @Nested
  class NoKeywordCondition {

    @Test
    void nullKeyword_returnsAllSeeded() {
      assertThat(searchKeyword(null)).hasSize(4);
    }

    @Test
    void emptyKeyword_returnsAllSeeded() {
      assertThat(searchKeyword("")).hasSize(4);
    }

    @Test
    void blankKeyword_returnsAllSeeded() {
      assertThat(searchKeyword("   ")).hasSize(4);
    }
  }

  @Nested
  class CombinedWithOtherConditions {

    @Test
    void keywordAndCategory_areAnded() {
      assertThat(search(ResourceSpecifications.search(ResourceCategory.ROOM, "会議室", false)))
          .containsExactly("旧会議室", "第1会議室 A");
    }

    @Test
    void keywordAndActiveOnly_excludesInactive() {
      assertThat(search(ResourceSpecifications.search(null, "会議室", true)))
          .containsExactly("プロジェクター", "第1会議室 A");
    }

    @Test
    void keywordAndCategoryAndActiveOnly_areAllAnded() {
      assertThat(search(ResourceSpecifications.search(ResourceCategory.ROOM, "会議室", true)))
          .containsExactly("第1会議室 A");
    }

    @Test
    void categoryOnly_withoutKeyword() {
      assertThat(search(ResourceSpecifications.search(ResourceCategory.ROOM, null, false)))
          .containsExactly("旧会議室", "第1会議室 A");
    }

    @Test
    void activeOnlyWithoutKeyword_excludesInactive() {
      assertThat(search(ResourceSpecifications.search(null, null, true)))
          .containsExactly("プロジェクター", "社用車 Van", "第1会議室 A");
    }

    @Test
    void noConditions_returnsAllSeeded() {
      assertThat(search(ResourceSpecifications.search(null, null, false))).hasSize(4);
    }
  }
}
