package com.example.bookflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.bookflow.application.exception.ValidationException;
import com.example.bookflow.support.SearchKeywordArbitraries;
import java.util.Optional;
import java.util.regex.Pattern;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/** {@link ResourceSearchKeyword} のプロパティベーステスト。 */
class ResourceSearchKeywordPropertyTest {

  @Provide
  Arbitrary<String> texts() {
    return SearchKeywordArbitraries.searchTexts();
  }

  @Provide
  Arbitrary<String> shortTexts() {
    return SearchKeywordArbitraries.shortTexts();
  }

  @Property
  void escapeLike_roundTrip(@ForAll("texts") String text) {
    assertThat(unescape(ResourceSearchKeyword.escapeLike(text))).isEqualTo(text);
  }

  @Property
  void escapeLike_leavesNoUnescapedSpecialCharacter(@ForAll("texts") String text) {
    assertThat(ResourceSearchKeyword.escapeLike(text)).matches("(?:[^%_\\\\]|\\\\[%_\\\\])*+");
  }

  @Property
  void escapeLike_addsOneCharacterPerSpecialCharacter(@ForAll("texts") String text) {
    long specials = text.chars().filter(c -> c == '%' || c == '_' || c == '\\').count();
    String escaped = ResourceSearchKeyword.escapeLike(text);

    assertThat(escaped).hasSize(text.length() + (int) specials);
    if (specials == 0) {
      assertThat(escaped).isEqualTo(text);
    }
  }

  @Property
  void of_isIdempotent(@ForAll("texts") String text) {
    if (text.strip().length() > ResourceSearchKeyword.MAX_LENGTH) {
      return;
    }
    Optional<String> once = ResourceSearchKeyword.of(text).map(ResourceSearchKeyword::value);
    Optional<String> twice =
        once.flatMap(ResourceSearchKeyword::of).map(ResourceSearchKeyword::value);

    assertThat(twice).isEqualTo(once);
  }

  @Property
  void of_returnsStrippedValueWithinLimitOrThrows(@ForAll("texts") String text) {
    String stripped = text.strip();
    if (stripped.length() > ResourceSearchKeyword.MAX_LENGTH) {
      assertThatThrownBy(() -> ResourceSearchKeyword.of(text))
          .isInstanceOf(ValidationException.class);
    } else if (stripped.isEmpty()) {
      assertThat(ResourceSearchKeyword.of(text)).isEmpty();
    } else {
      assertThat(ResourceSearchKeyword.of(text))
          .map(ResourceSearchKeyword::value)
          .contains(stripped);
    }
  }

  @Property
  void escapedPattern_matchesLikeContains(
      @ForAll("shortTexts") String keyword,
      @ForAll("shortTexts") String prefix,
      @ForAll("shortTexts") String suffix) {
    String pattern = "%" + ResourceSearchKeyword.escapeLike(keyword) + "%";
    String containing = prefix + keyword + suffix;
    String replaced = prefix + keyword.replaceAll("[%_\\\\]", "x") + suffix;
    String unrelated = prefix + suffix;

    for (String target : new String[] {containing, replaced, unrelated}) {
      assertThat(like(target, pattern)).isEqualTo(target.contains(keyword));
    }
  }

  /** escapeLike の逆変換（テスト専用）。 */
  private static String unescape(String escaped) {
    StringBuilder result = new StringBuilder();
    for (int i = 0; i < escaped.length(); i++) {
      if (escaped.charAt(i) == '\\') {
        i++;
      }
      result.append(escaped.charAt(i));
    }
    return result.toString();
  }

  /** エスケープ文字を {@code \} とする SQL の LIKE を正規表現で再現する（テスト専用のオラクル）。 */
  private static boolean like(String target, String pattern) {
    StringBuilder regex = new StringBuilder();
    // 絵文字（サロゲートペア）を分割しないよう、コードポイント単位で読む
    int[] codePoints = pattern.codePoints().toArray();
    for (int i = 0; i < codePoints.length; i++) {
      int c = codePoints[i];
      if (c == '%') {
        regex.append(".*");
      } else if (c == '_') {
        regex.append('.');
      } else {
        if (c == '\\') {
          c = codePoints[++i];
        }
        regex.append(Pattern.quote(Character.toString(c)));
      }
    }
    return Pattern.compile(regex.toString(), Pattern.DOTALL).matcher(target).matches();
  }
}
