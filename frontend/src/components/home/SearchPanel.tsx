import styles from "@/app/page.module.scss";

export default function SearchPanel() {
  return (
    <form className={styles.searchPanel}>
      <label>
        <span>지역 선택</span>
        <select defaultValue="경기도 가평군">
          <option>경기도 가평군</option>
          <option>강원도 영월군</option>
          <option>충청북도 제천시</option>
        </select>
      </label>
      <label>
        <span>캠핑장 유형</span>
        <select defaultValue="전체">
          <option>전체</option>
          <option>오토캠핑</option>
          <option>글램핑</option>
          <option>차박</option>
        </select>
      </label>
      <label>
        <span>반경</span>
        <select defaultValue="50km">
          <option>30km</option>
          <option>50km</option>
          <option>100km</option>
        </select>
      </label>
      <button type="submit">검색하기</button>
    </form>
  );
}
