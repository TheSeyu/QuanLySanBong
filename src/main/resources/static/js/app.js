// Hỏi lại trước thao tác không thể hoàn tác: <form data-xac-nhan="Nội dung câu hỏi">
const hop = document.getElementById('hop-xac-nhan');
let choGui = null;
document.addEventListener('submit', (e) => {
  const f = e.target;
  if (f.dataset.xacNhan && !f.dataset.daHoi) {
    e.preventDefault();
    choGui = { f, nut: e.submitter };
    hop.querySelector('p').textContent = f.dataset.xacNhan;
    hop.showModal();
    return;
  }
  if (f.method === 'post') {
    // Tránh gửi hai lần khi bấm nhanh
    if (f.dataset.dangGui) { e.preventDefault(); return; }
    f.dataset.dangGui = '1';
  }
});
hop?.addEventListener('close', () => {
  if (hop.returnValue === 'dong-y' && choGui) {
    choGui.f.dataset.daHoi = '1';
    choGui.f.requestSubmit(choGui.nut || undefined);
  }
  choGui = null;
  hop.returnValue = '';
});
window.addEventListener('pageshow', () => document.querySelectorAll('form[data-dang-gui]').forEach((f) => {
  delete f.dataset.dangGui;
  delete f.dataset.daHoi;
}));

document.querySelectorAll('[data-in]').forEach((b) => b.addEventListener('click', () => window.print()));
document.querySelectorAll('[data-tu-gui]').forEach((i) => i.addEventListener('change', () => i.form.requestSubmit()));

// Lịch trống tự cập nhật mỗi 2 giây
const lich = document.getElementById('lich');
if (lich?.dataset.nguon) {
  const tomTat = document.getElementById('tom-tat');
  const veTomTat = () => {
    if (!tomTat) return;
    const o = lich.querySelector('input:checked');
    tomTat.textContent = o ? o.dataset.moTa : 'Chưa chọn khung giờ';
  };
  lich.addEventListener('change', veTomTat);
  let cu = null;
  let dangTai = false;
  const taiLai = async () => {
    if (document.hidden || dangTai) return;
    dangTai = true;
    try {
      const r = await fetch(lich.dataset.nguon);
      if (!r.ok || r.redirected) return;
      const moi = await r.text();
      if (cu !== null && moi !== cu) {
        const chon = lich.querySelector('input:checked')?.value;
        lich.innerHTML = new DOMParser().parseFromString(moi, 'text/html').getElementById('lich').innerHTML;
        if (chon) {
          const o = lich.querySelector(`input[value="${chon}"]`);
          if (o) o.checked = true;
          veTomTat();
          if (!o && tomTat) tomTat.textContent = 'Khung giờ bạn chọn vừa có người đặt, vui lòng chọn giờ khác.';
        }
      }
      cu = moi;
    } catch { /* mất mạng tạm thời: lần sau thử lại */ } finally { dangTai = false; }
  };
  taiLai();
  setInterval(taiLai, 2000);
  veTomTat();
}

// Đếm ngược thời hạn chuyển cọc
document.querySelectorAll('[data-con-giay]').forEach((el) => {
  const het = Date.now() + Number(el.dataset.conGiay) * 1000;
  const ve = () => {
    const s = Math.max(0, Math.round((het - Date.now()) / 1000));
    el.textContent = `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
  };
  ve();
  setInterval(ve, 1000);
});

// Chỉ hiện hướng dẫn của phương thức đang chọn
const phuongThuc = document.getElementById('phuong-thuc');
if (phuongThuc) {
  const ve = () => document.querySelectorAll('[data-huong-dan]').forEach((d) => { d.hidden = d.dataset.huongDan !== phuongThuc.value; });
  phuongThuc.addEventListener('change', ve);
  ve();
}

// Báo ngay khi chọn tệp quá 5MB, không đợi tải lên xong
document.querySelectorAll('input[type=file]').forEach((i) => i.addEventListener('change', () => {
  i.parentElement.querySelector('.loi-truong')?.remove();
  if (i.files[0]?.size > 5 * 1024 * 1024) {
    i.value = '';
    const p = document.createElement('p');
    p.className = 'loi-truong';
    p.textContent = 'Tệp quá lớn, tối đa 5MB';
    i.after(p);
  }
}));
