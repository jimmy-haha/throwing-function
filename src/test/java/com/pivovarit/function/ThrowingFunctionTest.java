package com.pivovarit.function;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

import static com.pivovarit.function.TestCommons.givenThrowingFunction;
import static java.util.stream.Collectors.toList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.PATH;

class ThrowingFunctionTest {

    @Test
    void shouldReturnOptional() {
        // given
        ThrowingFunction<Integer, Integer, Exception> f1 = i -> i;

        // when
        Optional<Integer> result = f1.lift().apply(42);

        // then
        assertThat(result.isPresent()).isTrue();
    }

    @Test
    void shouldReturnEmptyOptional() {
        // given
        ThrowingFunction<Integer, Integer, Exception> f1 = givenThrowingFunction();

        // when
        Optional<Integer> result = f1.lift().apply(42);

        // then
        assertThat(result.isPresent()).isFalse();
    }

    @Test
    void shouldThrowEx() {
        ThrowingFunction<Integer, Integer, Exception> f1 = givenThrowingFunction("custom exception message");

        assertThatThrownBy(() -> f1.apply(42))
          .isInstanceOf(Exception.class)
          .hasMessage("custom exception message");
    }

    @Test
    void shouldWrapInRuntimeExWhenUsingUnchecked() {

        //要map string 使之变成一个URI
        final ThrowingFunction<String, URI, Exception> f = URI::new; //这一步是要被try-catch接住的. 也是最后一步被调用
        final Function<String, URI> f2 = URI::create; //对比例子: create方法自带异常捕获
        //但是map要接收一个Function
        final Function<String, URI> unchecked = ThrowingFunction.unchecked(f);//这里面去执行上面一步, 用f.apply(string)
        //那这个f要通过参数传进来

        assertThatThrownBy(() -> Stream.of(". .")
          .map(unchecked)
//        .map(ThrowingFunction.unchecked(URI::new))
//        .map(path -> {
//              try {
//                  return new URI(path);
//              } catch (URISyntaxException e) {
//                  throw new RuntimeException(e);
//              }
//          })
          .collect(toList()))
          .isInstanceOf(RuntimeException.class)
          .hasMessage("Illegal character in path at index 1: . .")
          .hasCauseInstanceOf(URISyntaxException.class);
    }

    @Test
    void shouldWrapInOptionalWhenUsingStandardUtilsFunctions() {

        // when
        Long result = Stream.of(". .")
          .map(ThrowingFunction.lifted(URI::new))
          .filter(Optional::isPresent)
          .count();

        //then
        assertThat(result).isZero();

        //这里写了比较了lift和lifted的区别;一个静态调用传入f1, 另一个是f1的this调用
        ThrowingFunction<String, URI, Exception> f1 = URI::new;

        final long count = Stream.of(". .")
                .map(f1.lift())
                .filter(Optional::isPresent)
                .count();
        assertThat(count).isZero();
    }
}