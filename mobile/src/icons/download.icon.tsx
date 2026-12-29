import { IoDownloadOutline } from 'react-icons/io5';

interface DownloadIconProps {
  size?: number;
}

const DownloadIcon = ({ size }: DownloadIconProps) => {
  return <IoDownloadOutline size={size} />;
};

export default DownloadIcon;
