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
