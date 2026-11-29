package jpabook.jpashop.member.presentation;

import jakarta.validation.Valid;
import jpabook.jpashop.common.response.ApiResponse;
import jpabook.jpashop.member.application.MemberService;
import jpabook.jpashop.member.presentation.dto.SignupRequest;
import jpabook.jpashop.member.presentation.dto.SignupResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/member")
@RequiredArgsConstructor
public class MemberController {

	private final MemberService memberService;

	@PostMapping("/signup")
	public ResponseEntity<ApiResponse<SignupResponse>> signup(@RequestBody @Valid SignupRequest request) {
		SignupResponse signupResponse = SignupResponse.from(this.memberService.signup(request.toCommand())); // request -> command -> [entity] -> view -> response

		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(signupResponse));
	}

	@GetMapping("/all")
	public ResponseEntity<ApiResponse<List<SignupResponse>>> findAll() {
		List<SignupResponse> members = new ArrayList<>();

		this.memberService.findAll().forEach((member) -> members.add(SignupResponse.from(member)));

		return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(members));
	}

}
