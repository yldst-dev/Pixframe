import { IoImagesOutline } from 'react-icons/io5';

interface ImageIconProps {
  size?: number;
}

const ImageIcon = ({ size }: ImageIconProps) => {
  return <IoImagesOutline size={size} />;
};

export default ImageIcon;
