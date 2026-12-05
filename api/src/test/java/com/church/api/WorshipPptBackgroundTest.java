package com.church.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 예배 PPT 배경 그림: 관리자가 올리면 PPT 만들 때 서식의 배경을 이 그림으로 바꿈 */
class WorshipPptBackgroundTest extends IntegrationTest {

	private static final byte[] JPG = image("jpg");
	private static final String OCTET = "application/octet-stream";

	@Test
	@DisplayName("올리기 → 정보에 올린 시각 → 받기 → 빼기")
	void uploadGetDelete() {
		Client a = admin();
		a.delete("/api/worship-ppt/background").ok();
		assertThat(a.get("/api/worship-ppt/background").status()).isEqualTo(404);

		assertThat(a.putRaw("/api/worship-ppt/background", OCTET, JPG).ok().json().path("background_at").asString()).isNotBlank();
		assertThat(a.get("/api/worship-ppt").ok().json().path("background_at").asString()).isNotBlank();
		Res got = a.get("/api/worship-ppt/background").ok();
		assertThat(got.header("Content-Type")).startsWith("image/jpeg");

		assertThat(a.delete("/api/worship-ppt/background").ok().json().has("background_at")).isFalse();
		assertThat(a.get("/api/worship-ppt/background").status()).isEqualTo(404);
	}

	@Test
	@DisplayName("표지(첫 장) 배경은 나머지 배경과 따로 올리고 뺌")
	void cover() {
		Client a = admin();
		a.delete("/api/worship-ppt/cover").ok();
		a.delete("/api/worship-ppt/background").ok();
		assertThat(a.get("/api/worship-ppt/cover").status()).isEqualTo(404);

		assertThat(a.putRaw("/api/worship-ppt/cover", OCTET, JPG).ok().json().path("cover_at").asString()).isNotBlank();
		assertThat(a.get("/api/worship-ppt").ok().json().has("background_at")).isFalse();
		assertThat(a.get("/api/worship-ppt/cover").ok().header("Content-Type")).startsWith("image/jpeg");

		assertThat(a.delete("/api/worship-ppt/cover").ok().json().has("cover_at")).isFalse();
		assertThat(a.get("/api/worship-ppt/cover").status()).isEqualTo(404);
		assertThat(a.putRaw("/api/worship-ppt/cover", OCTET, "hello".getBytes()).status()).isEqualTo(400);
		assertThat(client().putRaw("/api/worship-ppt/cover", OCTET, JPG).status()).isEqualTo(401);
	}

	@Test
	@DisplayName("다음 주에도 쓸 칸: 저장하고 다시 읽기, 이상한 값 거절, 로그인 안 하면 401")
	void keep() {
		Client a = admin();
		String v = "{\"영광송\":\"62장\",\"교회소식\":\"1. 성탄 축하 예배\"}";
		a.put("/api/worship-ppt/keep", java.util.Map.of("keep", v)).ok();
		assertThat(a.get("/api/worship-ppt/keep").ok().json().path("keep").asString()).isEqualTo(v);
		assertThat(a.put("/api/worship-ppt/keep", java.util.Map.of("keep", "nope")).status()).isEqualTo(400);
		assertThat(client().get("/api/worship-ppt/keep").status()).isEqualTo(401);
		a.put("/api/worship-ppt/keep", java.util.Map.of("keep", "{}")).ok();
	}

	@Test
	@DisplayName("그림이 아닌 파일은 거절, 로그인 안 하면 401")
	void rejects() {
		Client a = admin();
		assertThat(a.putRaw("/api/worship-ppt/background", OCTET, "hello".getBytes()).status()).isEqualTo(400);
		assertThat(client().putRaw("/api/worship-ppt/background", OCTET, JPG).status()).isEqualTo(401);
		assertThat(client().get("/api/worship-ppt/background").status()).isEqualTo(401);
	}
}
