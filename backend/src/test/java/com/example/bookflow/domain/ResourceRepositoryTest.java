package com.example.bookflow.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link ResourceSpecifications#search} を実際の DB（H2）に対して検証するテスト。
 *
 * <p>Mockito ではクエリの中身（WHERE 句）を検証できないため、リポジトリを実際に呼んで結果を確認する。 構成は {@code ResourceControllerTest} と同じ
 * {@code @SpringBootTest} + {@code test} プロファイル。 各テストは {@code @Transactional} でロールバックされるため、後始末は不要。
 *
 * <p>他のテストが残したデータと混ざらないよう、検索語は固有の語 {@value #TOKEN} を使う。 テスト命名規約（ADR-018）: {@code
 * methodName_condition_expectedBehavior}
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ResourceRepositoryTest {

  /** 登録するリソースの名称・説明文に共通して含める、他のデータと被らない語。 */
  private static final String TOKEN = "rpt";

  @Autowired private ResourceRepository resourceRepository;

  private UUID roomActiveId; // 名称 "RPT会議室"（説明なし）
  private UUID descOnlyId; // 名称に語なし・説明文に "rpt"
  private UUID percentId; // 名称 "RPT%割引室"
  private UUID underscoreId; // 名称 "RPT_倉庫"
  private UUID roomInactiveId; // 無効な ROOM "RPT旧会議室"

  @BeforeEach
  void seed() {
    roomActiveId = save("RPT会議室", ResourceCategory.ROOM, true, null);
    descOnlyId = save("別名の機材", ResourceCategory.EQUIPMENT, true, "ご利用はrptまで");
    percentId = save("RPT%割引室", ResourceCategory.ROOM, true, null);
    underscoreId = save("RPT_倉庫", ResourceCategory.VEHICLE, true, null);
    roomInactiveId = save("RPT旧会議室", ResourceCategory.ROOM, false, null);
  }

  private UUID save(String name, ResourceCategory category, boolean isActive, String description) {
    return resourceRepository
        .saveAndFlush(Resource.create(name, category, null, null, false, isActive, description))
        .getId();
  }

  /** 検索条件を実際に DB へ発行し、ヒットしたリソースの ID を返す。 */
  private List<UUID> search(ResourceCategory category, boolean activeOnly, String keyword) {
    return resourceRepository
        .findAll(ResourceSpecifications.search(category, activeOnly, keyword))
        .stream()
        .map(Resource::getId)
        .toList();
  }

  @Test
  void search_keywordInName_returnsMatchingResourceOnly() {
    // 説明文が null の行でもエラーにならず、名称が一致した行だけが返る
    assertThat(search(null, false, "割引")).containsExactly(percentId);
  }

  @Test
  void search_keywordInDescription_returnsMatchingResourceOnly() {
    assertThat(search(null, false, "ご利用")).containsExactly(descOnlyId);
  }

  @Test
  void search_keywordWithDifferentCase_matchesRegardlessOfCase() {
    // 名称は大文字・説明文は小文字で登録している。検索語の大文字小文字を変えても同じ結果になる
    List<UUID> expected =
        List.of(roomActiveId, descOnlyId, percentId, underscoreId, roomInactiveId);

    assertThat(search(null, false, "rpt")).containsExactlyInAnyOrderElementsOf(expected);
    assertThat(search(null, false, "RPT")).containsExactlyInAnyOrderElementsOf(expected);
    assertThat(search(null, false, "RpT")).containsExactlyInAnyOrderElementsOf(expected);
  }

  @Test
  void search_keywordWithPercent_treatsPercentAsLiteral() {
    // "%" がワイルドカードなら "rpt" を含む全行が一致してしまう。文字どおりなら "RPT%割引室" だけ
    assertThat(search(null, false, "rpt%")).containsExactly(percentId);
  }

  @Test
  void search_keywordWithUnderscore_treatsUnderscoreAsLiteral() {
    // "_" がワイルドカードなら "RPT会議室" なども一致してしまう。文字どおりなら "RPT_倉庫" だけ
    assertThat(search(null, false, "rpt_")).containsExactly(underscoreId);
  }

  @Test
  void search_keywordWithCategory_combinesWithAnd() {
    // キーワード "rpt" かつ ROOM（無効な ROOM も含む）。EQUIPMENT・VEHICLE の行は除かれる
    assertThat(search(ResourceCategory.ROOM, false, TOKEN))
        .containsExactlyInAnyOrder(roomActiveId, percentId, roomInactiveId);
  }

  @Test
  void search_activeOnlyTrue_excludesInactiveResources() {
    assertThat(search(null, true, TOKEN))
        .containsExactlyInAnyOrder(roomActiveId, descOnlyId, percentId, underscoreId)
        .doesNotContain(roomInactiveId);

    // activeOnly=false なら無効なリソースも含まれる
    assertThat(search(null, false, TOKEN)).contains(roomInactiveId);

    // カテゴリ・キーワードとも AND で組み合わさる
    assertThat(search(ResourceCategory.ROOM, true, TOKEN))
        .containsExactlyInAnyOrder(roomActiveId, percentId);
  }

  @Test
  void search_nullOrBlankKeyword_doesNotNarrowResults() {
    List<UUID> all = search(null, false, null);

    // 登録した 5 件は、キーワードなしのとき全部含まれる
    assertThat(all).contains(roomActiveId, descOnlyId, percentId, underscoreId, roomInactiveId);

    // 空文字・空白のみ・全角空白のみは、null と同じ結果になる（絞り込まない）
    assertThat(search(null, false, "")).containsExactlyInAnyOrderElementsOf(all);
    assertThat(search(null, false, "   ")).containsExactlyInAnyOrderElementsOf(all);
    assertThat(search(null, false, "　")).containsExactlyInAnyOrderElementsOf(all);

    // キーワードなしでも activeOnly とカテゴリは効く
    assertThat(search(null, true, "  ")).doesNotContain(roomInactiveId);
    assertThat(search(ResourceCategory.VEHICLE, true, null)).contains(underscoreId);
  }
}
