package com.example.bookflow.domain;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * リソースリポジトリ。
 *
 * <p>ADMIN は全リソース（inactive 含む）を参照できるが、それ以外のロールは有効リソース（{@code is_active = true}）のみ。 ページネーション有り / 無し
 * の両形式を提供するのは、 {@code GET /api/resources?from&to} の空きフィルタが Java 側（{@link
 * com.example.bookflow.application.ResourceService}）で行われるため、 フィルタ前に全件を取得する必要があるためである。
 */
public interface ResourceRepository extends JpaRepository<Resource, UUID> {

  // ---- 悲観ロック（重複予約の直列化） ----

  /**
   * 指定 ID のリソースを悲観書き込みロック付きで取得する。
   *
   * <p>重複予約チェック（read-then-write）のレースコンディションを防ぐため、 {@code create} / {@code update} / {@code approve}
   * の各操作で {@code checkConflict} を呼ぶ前に取得する。 同一リソースへの並行操作がトランザクション終了まで直列化される。
   *
   * @param id リソース ID
   * @return ロック取得済みのリソース（存在しない場合は空）
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT r FROM Resource r WHERE r.id = :id")
  Optional<Resource> findByIdForUpdate(@Param("id") UUID id);

  // ---- 非 ADMIN 用（is_active = true のみ）----

  /** 有効リソース一覧をページネーションで返す。 */
  Page<Resource> findByIsActiveTrue(Pageable pageable);

  /** 有効リソース全件を返す（from/to フィルタ用）。 */
  List<Resource> findByIsActiveTrue();

  /** 有効リソースをカテゴリで絞り込んでページネーションで返す。 */
  Page<Resource> findByCategoryAndIsActiveTrue(ResourceCategory category, Pageable pageable);

  /** 有効リソースをカテゴリで絞り込んで全件返す（from/to フィルタ用）。 */
  List<Resource> findByCategoryAndIsActiveTrue(ResourceCategory category);

  // ---- ADMIN 用（inactive 含む）----

  /** リソースをカテゴリで絞り込んでページネーションで返す（inactive 含む）。 */
  Page<Resource> findByCategory(ResourceCategory category, Pageable pageable);

  /** リソースをカテゴリで絞り込んで全件返す（inactive 含む・from/to フィルタ用）。 */
  List<Resource> findByCategory(ResourceCategory category);

  // ---- キーワード検索用（name / description の部分一致）----

  /**
   * キーワード検索の共通 WHERE 句。
   *
   * <p>{@code category} は null で「全カテゴリ」、{@code activeOnly} が true で有効リソースのみ。 {@code pattern} は LIKE
   * パターン（{@code %} 付き・エスケープ文字は {@code !}）で、常に non-null で渡す。
   */
  String SEARCH_WHERE =
      " WHERE (:activeOnly = false OR r.isActive = true)"
          + " AND (:category IS NULL OR r.category = :category)"
          + " AND (LOWER(r.name) LIKE LOWER(:pattern) ESCAPE '!'"
          + " OR LOWER(r.description) LIKE LOWER(:pattern) ESCAPE '!')";

  /**
   * キーワードに部分一致するリソースをページネーションで返す。
   *
   * @param category カテゴリ（null の場合は全カテゴリ）
   * @param pattern LIKE パターン（エスケープ文字は {@code !}）
   * @param activeOnly true の場合は有効リソースのみ
   * @param pageable ページネーション
   * @return リソースページ
   */
  @Query(
      value = "SELECT r FROM Resource r" + SEARCH_WHERE,
      countQuery = "SELECT count(r) FROM Resource r" + SEARCH_WHERE)
  Page<Resource> searchPaged(
      @Param("category") ResourceCategory category,
      @Param("pattern") String pattern,
      @Param("activeOnly") boolean activeOnly,
      Pageable pageable);

  /**
   * キーワードに部分一致するリソースを全件返す（from/to フィルタ用）。
   *
   * @param category カテゴリ（null の場合は全カテゴリ）
   * @param pattern LIKE パターン（エスケープ文字は {@code !}）
   * @param activeOnly true の場合は有効リソースのみ
   * @return リソース一覧
   */
  @Query("SELECT r FROM Resource r" + SEARCH_WHERE)
  List<Resource> searchAll(
      @Param("category") ResourceCategory category,
      @Param("pattern") String pattern,
      @Param("activeOnly") boolean activeOnly);
}
