"""Run from the repository root with Python 3 and a Java 17+ JDK."""
import subprocess
import tempfile
from pathlib import Path
from html.parser import HTMLParser


class Videos(HTMLParser):
    def __init__(self):
        super().__init__()
        self.players = []
        self.links = []

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == 'iframe':
            self.players.append((attrs['title'], attrs['src']))
        if tag == 'a' and 'youtube.com/watch?' in attrs.get('href', ''):
            self.links.append(attrs['href'])


title = '나의 밴드 동아리 공연 영상'
video_id = 'Je6GAFPEQMQ'
url = 'https://www.youtube.com/watch?v=' + video_id
base = title + '\t' + url
with tempfile.TemporaryDirectory() as tmp:
    data, page = (Path(tmp) / name for name in ('input.tsv', 'index.html'))

    def generate(content):
        data.write_text(content, encoding='utf8')
        return subprocess.run(['java', 'Portfolio.java', str(data), str(page)],
                              capture_output=True, encoding='utf8')

    def check_entries(content, entries):
        result = generate(content)
        assert result.returncode == 0, result.stderr
        view = Videos()
        view.feed(page.read_text(encoding='utf8'))
        assert view.players == [(t, 'https://www.youtube-nocookie.com/embed/' + i) for t, i in entries]
        assert view.links == ['https://www.youtube.com/watch?v=' + i for t, i in entries]

    current = generate(Path('performances.tsv').read_text(encoding='utf8'))
    assert current.returncode == 0, current.stderr
    assert page.read_text(encoding='utf8') == Path('docs/index.html').read_text(encoding='utf8')
    check_entries(base, [(title, video_id)])
    print('PASS 기존 공연 및 제출 HTML 일치')
    check_entries(base + '\n테스트 <A&B>\thttps://youtu.be/AbCdEf12345',
                  [(title, video_id), ('테스트 <A&B>', 'AbCdEf12345')])
    print('PASS 두 번째 공연 추가, 순서 및 특수문자 유지')
    previous = page.read_bytes()
    for label, bad in [('빈 제목', '\t' + url), ('중복', '다른 제목\thttps://youtu.be/' + video_id),
                       ('잘못된 주소', '공연\thttps://example.org/watch?v=' + video_id)]:
        result = generate(base + '\n' + bad)
        assert result.returncode == 1 and '2행' in result.stderr
        assert page.read_bytes() == previous
        print('PASS', label, '거부 및 직전 HTML 유지')
    check_entries('', [])
    assert '등록된 공연 영상이 없습니다.' in page.read_text(encoding='utf8')
    print('PASS 빈 목록 안내')
