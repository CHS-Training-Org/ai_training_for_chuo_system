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
 *
 * <p>キーワード検索（{@code keyword}）は、ロール・カテゴリの条件が省略可能な JPQL 2 本（{@link #searchByKeyword} / {@link
 * #searchAllByKeyword}）で行う。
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

  // ---- キーワード検索（名称・説明文への部分一致）----

  /**
   * キーワード検索の共通条件（JPQL）。
   *
   * <p>{@code category} が null ならカテゴリで絞らない。{@code activeOnly} が false なら inactive も含む。 {@code
   * pattern} は Service が小文字化・エスケープ済みの LIKE パターン（{@code %...%}）で、エスケープ文字は {@code !}。 {@code
   * description} は null になり得るため {@code coalesce} で空文字に置き換える。
   */
  String KEYWORD_WHERE =
      " WHERE (:category IS NULL OR r.category = :category)"
          + " AND (:activeOnly = false OR r.isActive = true)"
          + " AND (lower(r.name) LIKE :pattern ESCAPE '!'"
          + " OR lower(coalesce(r.description, '')) LIKE :pattern ESCAPE '!')";

  /**
   * キーワードに部分一致するリソースをページネーションで返す。
   *
   * @param category カテゴリ（null の場合は全カテゴリ）
   * @param activeOnly true なら有効リソースのみ
   * @param pattern 小文字化・エスケープ済みの LIKE パターン（null 不可）
   * @param pageable ページネーション
   * @return リソースのページ
   */
  @Query(
      value = "SELECT r FROM Resource r" + KEYWORD_WHERE,
      countQuery = "SELECT count(r) FROM Resource r" + KEYWORD_WHERE)
  Page<Resource> searchByKeyword(
      @Param("category") ResourceCategory category,
      @Param("activeOnly") boolean activeOnly,
      @Param("pattern") String pattern,
      Pageable pageable);

  /**
   * キーワードに部分一致するリソースを全件返す（from/to フィルタ用）。
   *
   * @param category カテゴリ（null の場合は全カテゴリ）
   * @param activeOnly true なら有効リソースのみ
   * @param pattern 小文字化・エスケープ済みの LIKE パターン（null 不可）
   * @return リソースのリスト
   */
  @Query("SELECT r FROM Resource r" + KEYWORD_WHERE)
  List<Resource> searchAllByKeyword(
      @Param("category") ResourceCategory category,
      @Param("activeOnly") boolean activeOnly,
      @Param("pattern") String pattern);
}
