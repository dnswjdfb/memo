package kr.hs.after.memo.Controller;

import jakarta.servlet.http.HttpSession;
import kr.hs.after.memo.dto.memoDTO;
import kr.hs.after.memo.dto.memoDTO2;
import kr.hs.after.memo.service.memoService;
import kr.hs.after.memo.service.memoService2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class memoController {
    @Autowired
    private memoService service;
    @Autowired
    private memoService2 service2;

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/signup_form")
    public String singup_form() {
        return "signup_form";
    }

    @PostMapping("/signup")
    public String signup(memoDTO dto) {
        service.insert(dto);
        return "redirect:/";
    }

    @GetMapping("/write")
    public String login_form() {
        return "login";
    }

    @PostMapping("/write")
    public String write(@RequestParam("id") String id, @RequestParam("pw") String pw) {
        memoDTO dto = service.loginSelect(id);
        if (dto != null) {
            if (dto.getPw().equals(pw)) {
                System.out.println("로그인 성공");
                return "write_form";
            } else {
                System.out.println("로그인 실패");
                return "login";
            }
        }
        return "login";
    }

    @GetMapping("/write_form")
    public String write_form() {
        return "write_form";
    }

    @PostMapping("/wr")
    public String wr(memoDTO2 dto, Model model) {
        service2.insertMemo(dto);
        return "redirect:/list";
    }

    @GetMapping("/list")
    public String list(Model model) {
        List<memoDTO2> dto = service2.select();
        model.addAttribute("dto", dto);
        System.out.println(dto);
        return "list";
    }

    @GetMapping("/delete/{idx}")
    public String delete_form(@PathVariable("idx") int idx, Model model) {
        model.addAttribute("idx", idx);
        return "delete_form";
    }

    /**
     * 수정·삭제하려는 "그 메모"의 id/pw 와 일치하는지 확인한다.
     * 예전에는 id 로만 메모를 찾아서
     *  - 다른 메모의 id/pw 로 아무 메모나 지우거나 고칠 수 있었고
     *  - 같은 id 로 쓴 메모가 2개 이상이면 selectOne 이 여러 행을 받아 500 에러가 났다.
     */
    private memoDTO2 findOwnedMemo(int idx, String id, String pw) {
        memoDTO2 memo = service2.selectByIdx(idx);
        if (memo == null || memo.getId() == null || memo.getPw() == null) {
            return null;
        }
        if (memo.getId().equals(id) && memo.getPw().equals(pw)) {
            return memo;
        }
        return null;
    }

    @PostMapping("/delete")
    public String delete(@RequestParam("idx") int idx, @RequestParam("id") String id, @RequestParam("pw") String pw, Model model) {
        if (findOwnedMemo(idx, id, pw) == null) {
            model.addAttribute("idx", idx);
            return "delete_form";
        }
        service2.delete(idx);
        return "redirect:/list";
    }

    @GetMapping("/update/{idx}")
    public String update_form(@PathVariable("idx") int idx, Model model) {
        model.addAttribute("idx", idx);
        return "update_form";
    }

    @PostMapping("/update")
    public String update(@RequestParam("idx") int idx, @RequestParam("id") String id, @RequestParam("pw") String pw,
                         Model model, HttpSession session) {
        memoDTO2 memo = findOwnedMemo(idx, id, pw);
        if (memo == null) {
            model.addAttribute("idx", idx);
            return "update_form";
        }
        // 확인을 통과한 메모 번호만 세션에 기억해 두고, 실제 수정 요청에서 다시 확인한다
        session.setAttribute(EDITABLE_IDX, idx);
        model.addAttribute("idx", idx);
        model.addAttribute("dto", memo);
        return "update";
    }

    @PostMapping("/update_done")
    public String update_done(memoDTO2 dto, @RequestParam("idx") int idx, HttpSession session) {
        // 확인 단계를 건너뛰고 /update_done 을 바로 호출하면 수정할 수 없다
        Object editable = session.getAttribute(EDITABLE_IDX);
        if (!(editable instanceof Integer) || (Integer) editable != idx) {
            return "redirect:/update/" + idx;
        }
        session.removeAttribute(EDITABLE_IDX);
        dto.setIdx(idx);
        service2.update(dto);
        return "redirect:/list";
    }

    private static final String EDITABLE_IDX = "editableIdx";
}

