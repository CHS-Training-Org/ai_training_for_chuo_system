package com.example.bookflow.support;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Tuple;

/** 検索キーワードの jqwik ジェネレーター。LIKE の特殊文字と空白を高い確率で含める。 */
public final class SearchKeywordArbitraries {

  private SearchKeywordArbitraries() {}

  /** 長さ 0 から 150 程度の検索文字列。境界値（空、100、101、空白だけ、特殊文字だけ）を含む。 */
  public static Arbitrary<String> searchTexts() {
    Arbitrary<String> mixed = fragments().list().ofMaxSize(150).map(list -> String.join("", list));
    // 長さの上限を超える入力を確実に出す
    Arbitrary<String> overLimit =
        fragments().list().ofMinSize(101).ofMaxSize(150).map(list -> String.join("", list));
    Arbitrary<String> boundaries =
        Arbitraries.of(
            "", " ", "\u3000\t ", "%", "_", "\\", "\\%_", "a".repeat(100), "a".repeat(101));
    return Arbitraries.frequencyOf(
        Tuple.of(8, mixed), Tuple.of(2, overLimit), Tuple.of(1, boundaries));
  }

  /** 短い検索文字列。照合の性質で、前後に別の文字列を足して使う。 */
  public static Arbitrary<String> shortTexts() {
    return fragments().list().ofMaxSize(8).map(list -> String.join("", list));
  }

  private static Arbitrary<String> fragments() {
    Arbitrary<String> special = Arbitraries.of("%", "_", "\\");
    Arbitrary<String> spaces = Arbitraries.of(" ", "\u3000", "\t");
    Arbitrary<String> normal = Arbitraries.of("a", "B", "z", "0", "9", "あ", "ア", "会", "室", "😀");
    return Arbitraries.frequencyOf(Tuple.of(3, special), Tuple.of(1, spaces), Tuple.of(4, normal));
  }
}
